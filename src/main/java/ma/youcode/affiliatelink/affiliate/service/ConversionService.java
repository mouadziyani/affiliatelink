package ma.youcode.affiliatelink.affiliate.service;

import lombok.RequiredArgsConstructor;
import ma.youcode.affiliatelink.affiliate.dto.request.PostbackReqDto;
import ma.youcode.affiliatelink.affiliate.dto.response.ConversionResDto;
import ma.youcode.affiliatelink.affiliate.dto.response.PostbackResult;
import ma.youcode.affiliatelink.affiliate.entity.Click;
import ma.youcode.affiliatelink.affiliate.entity.Conversion;
import ma.youcode.affiliatelink.affiliate.entity.Participation;
import ma.youcode.affiliatelink.affiliate.enums.ConversionType;
import ma.youcode.affiliatelink.affiliate.repository.ClickRepository;
import ma.youcode.affiliatelink.affiliate.repository.ConversionRepository;
import ma.youcode.affiliatelink.affiliate.repository.ParticipationRepository;
import ma.youcode.affiliatelink.offer.CampaignInfo;
import ma.youcode.affiliatelink.offer.OfferApi;
import ma.youcode.affiliatelink.shared.exception.ConflictException;
import ma.youcode.affiliatelink.shared.exception.ResourceNotFoundException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.Optional;

@Service
@RequiredArgsConstructor
public class ConversionService {

    private final ConversionRepository conversionRepository;
    private final ClickRepository clickRepository;
    private final ParticipationRepository participationRepository;
    private final OfferApi offerApi;
    private final CommissionService commissionService;

    // la marque déclare une vente ou une inscription
    @Transactional
    public PostbackResult declare(Long advertiserId, PostbackReqDto request) {

        // 1. idempotence en premier : déjà reçue -> 200, rien n'est créé
        Optional<Conversion> existing =
                conversionRepository.findByAdvertiserIdAndOrderId(advertiserId, request.orderId());
        if (existing.isPresent()) {
            return new PostbackResult(toDto(existing.get()), false);
        }

        // 2. le clic doit exister (404)
        Click click = clickRepository.findById(request.clickId())
                .orElseThrow(() -> new ResourceNotFoundException("Click not found"));
        Participation participation = participationRepository.findById(click.getParticipationId())
                .orElseThrow(() -> new ResourceNotFoundException("Participation not found"));
        CampaignInfo campaign = offerApi.getCampaign(click.getCampaignId());

        // 3. seulement sur ses propres campagnes (403)
        if (!campaign.advertiserId().equals(advertiserId)) {
            throw new AccessDeniedException("Not your campaign");
        }

        // 4. clic de moins de 30 jours (409)
        if (click.getCreatedAt().isBefore(LocalDateTime.now().minusDays(30))) {
            throw new ConflictException("Click is older than 30 days");
        }

        // 5. le type doit correspondre au modèle de la campagne (409)
        if (!typeMatchesModel(request.type(), campaign.payoutModel())) {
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
            throw new ConflictException("Campaign budget is exhausted");
        }

        return new PostbackResult(toDto(saved), true);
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

    private ConversionResDto toDto(Conversion c) {
        return new ConversionResDto(c.getId(), c.getClickId(), c.getCampaignId(), c.getOrderId(), c.getType());
    }
}