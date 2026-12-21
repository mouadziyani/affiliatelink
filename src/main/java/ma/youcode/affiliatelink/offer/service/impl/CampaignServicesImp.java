package ma.youcode.affiliatelink.offer.service.impl;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import ma.youcode.affiliatelink.offer.CampaignStatusChanged;
import ma.youcode.affiliatelink.offer.dto.request.CampaignReqDto;
import ma.youcode.affiliatelink.offer.dto.response.CampaignResDto;
import ma.youcode.affiliatelink.offer.entity.Campaign;
import ma.youcode.affiliatelink.offer.entity.Offer;
import ma.youcode.affiliatelink.offer.enums.CampaignStatus;
import ma.youcode.affiliatelink.offer.enums.PayoutModel;
import ma.youcode.affiliatelink.offer.mapper.OfferMapper;
import ma.youcode.affiliatelink.offer.repository.CampaignRepository;
import ma.youcode.affiliatelink.offer.repository.OfferRepository;
import ma.youcode.affiliatelink.offer.service.inter.CampaignService;
import ma.youcode.affiliatelink.profile.AdvertiserApi;
import ma.youcode.affiliatelink.shared.exception.ConflictException;
import ma.youcode.affiliatelink.shared.exception.ResourceNotFoundException;
import ma.youcode.affiliatelink.shared.metrics.AffiliateMetrics;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;
import java.util.Objects;

@Slf4j
@Service
@RequiredArgsConstructor
public class CampaignServicesImp implements CampaignService {
    private final CampaignRepository campaignRepository;
    private final OfferRepository offerRepository;
    private final AdvertiserApi advertiserApi;
    private final ApplicationEventPublisher eventPublisher;
    private final OfferMapper mapper;
    private final AffiliateMetrics metrics;

    @Override
    @Transactional
    public CampaignResDto create(Long offerId, Long advertiserId, CampaignReqDto dto) {
        Offer offer = offerRepository.findById(offerId)
                .orElseThrow(() -> new ResourceNotFoundException("Offer not found"));

        if (!offer.getAdvertiserId().equals(advertiserId)) {
            throw new AccessDeniedException("You can only manage your own offers");   // → 403
        }
        if (!advertiserApi.existsById(offer.getAdvertiserId()))
            throw new ResourceNotFoundException("Advertiser not found");
        if (!advertiserApi.isActive(offer.getAdvertiserId()))
            throw new ConflictException("Advertiser account must be active");
        if (!dto.endDate().isAfter(dto.startDate()))
            throw new ConflictException("Campaign end date must be after start date");
        if (dto.payoutModel() == PayoutModel.CPA_PERCENT) {
            if (dto.payoutValue().compareTo(BigDecimal.ZERO) < 0 || dto.payoutValue().compareTo(BigDecimal.valueOf(100)) > 0)
                throw new ConflictException("CPA percentage must be between 0 and 100");
        } else if (dto.payoutValue().compareTo(BigDecimal.ZERO) <= 0)
            throw new ConflictException("Payout value must be positive");

        Campaign campaign = mapper.toEntity(dto);
        offer.addCampaign(campaign);
        Campaign saved = campaignRepository.save(campaign);
        log.info("Campaign {} created for offer {}", saved.getId(), offerId);
        return mapper.toDto(saved);
    }

    @Override
    @Transactional
    public void changeStatus(Long id, Long advertiserId, CampaignStatus status) {
        Campaign campaign = campaignRepository.findLockedById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Campaign not found"));

        if (!campaign.getOffer().getAdvertiserId().equals(advertiserId)) {
            throw new AccessDeniedException("You can only manage your own campaigns");   // → 403
        }
        if (status == CampaignStatus.ACTIVE) {
            // une seule campagne active par offre : les autres passent en pause
            List<Campaign> current = campaignRepository.findByOfferIdAndStatus(campaign.getOffer().getId(), CampaignStatus.ACTIVE);
            for (Campaign other : current) {
                if (!Objects.equals(other.getId(), id)) {
                    other.transitionTo(CampaignStatus.PAUSED);
                    publishStatus(other);
                }
            }
            campaignRepository.flush();
        }
        try {
            campaign.transitionTo(status);
        } catch (ConflictException e) {
            log.warn("Campaign {} transition to {} refused", id, status);
            throw e;
        }
        publishStatus(campaign);
        log.info("Campaign {} is now {}", id, status);
    }

    @Override
    @Transactional(readOnly = true)
    public List<CampaignResDto> getActive() {
        return mapper.toCampaignDtos(campaignRepository.findByStatus(CampaignStatus.ACTIVE));
    }

    @Override
    @Transactional(readOnly = true)
    public List<CampaignResDto> getByStatus(CampaignStatus status) {
        return mapper.toCampaignDtos(campaignRepository.findByStatus(status));
    }

    @Override
    @Transactional(readOnly = true)
    public List<CampaignResDto> getByOffer(Long offerId) {
        return mapper.toCampaignDtos(campaignRepository.findByOfferIdAndStatus(offerId, CampaignStatus.ACTIVE));
    }

    // US8 : advertiser suspendu -> ses campagnes actives passent en pause
    @Override
    @Transactional
    public void pauseActiveForAdvertiser(Long advertiserId) {
        int paused = 0;
        for (Campaign campaign : campaignRepository.findByOfferAdvertiserIdAndStatus(advertiserId, CampaignStatus.ACTIVE)) {
            if (campaign.pauseIfActive()) {
                publishStatus(campaign);
                paused++;
            }
        }
        // métrique affiliate.campagnes.pauses, cause advertiser_suspendu (une seule fois, avec le total)
        if (paused > 0) {
            metrics.campaignsPaused("advertiser_suspendu", paused);
        }
        log.info("{} active campaign(s) of advertiser {} paused after suspension", paused, advertiserId);
    }

    // US8 : budget épuisé -> la campagne passe en PAUSED
    @Override
    @Transactional
    public void pauseForExhaustedBudget(Long campaignId) {
        campaignRepository.findLockedById(campaignId).ifPresent(campaign -> {
            if (campaign.pauseIfActive()) {
                publishStatus(campaign);
                metrics.campaignsPaused("budget_epuise", 1);
                log.info("Campaign {} paused: budget exhausted", campaignId);
            }
        });
    }

    // US8 : affiliate écoute cet événement pour activer / désactiver les liens
    private void publishStatus(Campaign campaign) {
        eventPublisher.publishEvent(new CampaignStatusChanged(campaign.getId(), campaign.getStatus().name()));
    }
}