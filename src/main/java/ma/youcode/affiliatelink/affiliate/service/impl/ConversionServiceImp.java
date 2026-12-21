package ma.youcode.affiliatelink.affiliate.service.impl;

import io.micrometer.core.instrument.Timer;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import ma.youcode.affiliatelink.affiliate.config.AffiliateProperties;
import ma.youcode.affiliatelink.affiliate.dto.request.PostbackReqDto;
import ma.youcode.affiliatelink.affiliate.dto.response.PostbackResult;
import ma.youcode.affiliatelink.affiliate.entity.Click;
import ma.youcode.affiliatelink.affiliate.entity.Conversion;
import ma.youcode.affiliatelink.affiliate.entity.Participation;
import ma.youcode.affiliatelink.affiliate.enums.ConversionType;
import ma.youcode.affiliatelink.affiliate.mapper.AffiliateMapper;
import ma.youcode.affiliatelink.affiliate.repository.ClickRepository;
import ma.youcode.affiliatelink.affiliate.repository.ConversionRepository;
import ma.youcode.affiliatelink.affiliate.repository.ParticipationRepository;
import ma.youcode.affiliatelink.affiliate.service.inter.CommissionService;
import ma.youcode.affiliatelink.affiliate.service.inter.ConversionService;
import ma.youcode.affiliatelink.offer.CampaignInfo;
import ma.youcode.affiliatelink.offer.OfferApi;
import ma.youcode.affiliatelink.shared.exception.ConflictException;
import ma.youcode.affiliatelink.shared.exception.ResourceNotFoundException;
import ma.youcode.affiliatelink.shared.metrics.AffiliateMetrics;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import io.micrometer.observation.annotation.Observed;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.Optional;

@Slf4j
@Service
@RequiredArgsConstructor
public class ConversionServiceImp implements ConversionService {

    private final ConversionRepository conversionRepository;
    private final ClickRepository clickRepository;
    private final ParticipationRepository participationRepository;
    private final OfferApi offerApi;
    private final CommissionService commissionService;
    private final AffiliateMapper mapper;
    private final AffiliateProperties properties;
    private final AffiliateMetrics metrics;

    // la marque déclare une vente ou une inscription.
    // Chaque refus est loggé avec sa raison et compté dans la métrique affiliate.postbacks.
    // Jamais de numéro de commande, d'email ou d'IP dans les logs : seulement des identifiants techniques.
    @Override
    @Transactional
    @Observed(name = "affiliate.postback.declare", contextualName = "declarer-postback")
    public PostbackResult declare(Long advertiserId, PostbackReqDto request) {
        // démarre le chronomètre : la durée est enregistrée à chaque sortie
        Timer.Sample sample = metrics.startPostback();

        // 1. idempotence en premier : déjà reçue -> 200, rien n'est créé
        Optional<Conversion> existing =
                conversionRepository.findByAdvertiserIdAndOrderId(advertiserId, request.orderId());
        if (existing.isPresent()) {
            log.info("Postback ignored (DOUBLON): conversion {} already exists for advertiser {}",
                    existing.get().getId(), advertiserId);
            metrics.postback(sample, "doublon", "AUCUNE");
            return new PostbackResult(mapper.toDto(existing.get()), false);
        }

        // 2. le clic doit exister (404)
        Optional<Click> foundClick = clickRepository.findById(request.clickId());
        if (foundClick.isEmpty()) {
            log.warn("Postback refused (CLIC_INCONNU): unknown click for advertiser {}", advertiserId);
            metrics.postback(sample, "refuse", "CLIC_INCONNU");
            throw new ResourceNotFoundException("Click not found");
        }
        Click click = foundClick.get();
        Participation participation = participationRepository.findById(click.getParticipationId())
                .orElseThrow(() -> new ResourceNotFoundException("Participation not found"));
        CampaignInfo campaign = offerApi.getCampaign(click.getCampaignId());

        // 3. seulement sur ses propres campagnes (403)
        if (!campaign.advertiserId().equals(advertiserId)) {
            log.warn("Postback refused (AUTRE_MARQUE): advertiser {} declared on campaign {}",
                    advertiserId, campaign.id());
            metrics.postback(sample, "refuse", "AUTRE_MARQUE");
            throw new AccessDeniedException("Not your campaign");
        }

        // 4. clic dans la fenêtre d'attribution (409)
        if (click.getCreatedAt().isBefore(LocalDateTime.now().minus(properties.attributionWindow()))) {
            log.warn("Postback refused (FENETRE_DEPASSEE): click {} is older than {} on campaign {}",
                    click.getId(), properties.attributionWindow(), campaign.id());
            metrics.postback(sample, "refuse", "FENETRE_DEPASSEE");
            throw new ConflictException("Click is outside the attribution window");
        }

        // 5. le type doit correspondre au modèle de la campagne (409)
        if (!typeMatchesModel(request.type(), campaign.payoutModel())) {
            log.warn("Postback refused (TYPE_INCOMPATIBLE): type {} on a {} campaign {}",
                    request.type(), campaign.payoutModel(), campaign.id());
            metrics.postback(sample, "refuse", "TYPE_INCOMPATIBLE");
            throw new ConflictException("Type does not match the campaign payout model");
        }

        // 6. on enregistre la conversion
        Conversion conversion = new Conversion();
        conversion.setClickId(click.getId());
        conversion.setParticipationId(participation.getId());
        conversion.setCampaignId(campaign.id());
        conversion.setAdvertiserId(advertiserId);
        conversion.setOrderId(request.orderId());
        conversion.setType(request.type());
        Conversion saved = conversionRepository.save(conversion);

        // 7. US4 : la commission. Budget épuisé -> 409 et tout est annulé (rollback)
        BigDecimal amount = commissionAmount(campaign, request.orderAmount());
        boolean created = commissionService.create(campaign, participation, amount, saved.getId(), null);
        if (!created) {
            log.warn("Postback refused (BUDGET_EPUISE): campaign {} has no budget left", campaign.id());
            metrics.postback(sample, "refuse", "BUDGET_EPUISE");
            throw new ConflictException("Campaign budget is exhausted");
        }

        log.info("Postback accepted: conversion {} on campaign {} (participation {})",
                saved.getId(), campaign.id(), participation.getId());
        metrics.postback(sample, "accepte", "AUCUNE");
        return new PostbackResult(mapper.toDto(saved), true);
    }

    // CPL -> inscription, CPA -> vente, CPC -> aucune déclaration (on paie au clic)
    private boolean typeMatchesModel(ConversionType type, String payoutModel) {
        return switch (payoutModel) {
            case "CPL" -> type == ConversionType.LEAD;
            case "CPA_FIXED", "CPA_PERCENT" -> type == ConversionType.SALE;
            default -> false;
        };
    }

    // montant fixe, ou pourcentage de la commande en CPA_PERCENT
    private BigDecimal commissionAmount(CampaignInfo campaign, BigDecimal orderAmount) {
        if (campaign.payoutModel().equals("CPA_PERCENT")) {
            if (orderAmount == null) {
                throw new ConflictException("orderAmount is required for a percentage campaign");
            }
            return orderAmount.multiply(campaign.payoutValue())
                    .divide(BigDecimal.valueOf(100), 2, RoundingMode.HALF_UP);
        }
        return campaign.payoutValue();
    }
}