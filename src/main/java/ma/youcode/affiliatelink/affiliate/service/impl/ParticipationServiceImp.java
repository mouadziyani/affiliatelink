package ma.youcode.affiliatelink.affiliate.service.impl;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import ma.youcode.affiliatelink.affiliate.config.AffiliateProperties;
import ma.youcode.affiliatelink.affiliate.dto.response.ParticipationResDto;
import ma.youcode.affiliatelink.affiliate.entity.CampaignBudget;
import ma.youcode.affiliatelink.affiliate.entity.Participation;
import ma.youcode.affiliatelink.affiliate.mapper.AffiliateMapper;
import ma.youcode.affiliatelink.affiliate.repository.CampaignBudgetRepository;
import ma.youcode.affiliatelink.affiliate.repository.ParticipationRepository;
import ma.youcode.affiliatelink.affiliate.service.inter.ParticipationService;
import ma.youcode.affiliatelink.offer.CampaignInfo;
import ma.youcode.affiliatelink.offer.OfferApi;
import ma.youcode.affiliatelink.profile.ProfileApi;
import ma.youcode.affiliatelink.shared.exception.ConflictException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class ParticipationServiceImp implements ParticipationService {

    private final ParticipationRepository participationRepository;
    private final CampaignBudgetRepository budgetRepository;
    private final ProfileApi profileApi;
    private final OfferApi offerApi;
    private final AffiliateMapper mapper;
    private final AffiliateProperties properties;

    @Override
    @Transactional
    public ParticipationResDto join(Long publisherId, Long campaignId) {

        if (!profileApi.isActive(publisherId)) {
            log.warn("Inactive publisher {} tried to join campaign {}", publisherId, campaignId);
            throw new ConflictException("Publisher is not active");
        }

        CampaignInfo campaign = offerApi.getCampaign(campaignId);
        if (!campaign.isActive()) {
            log.warn("Publisher {} tried to join inactive campaign {}", publisherId, campaignId);
            throw new ConflictException("Campaign is not active");
        }

        if (participationRepository.existsByPublisherIdAndCampaignId(publisherId, campaignId)) {
            throw new ConflictException("Already joined this campaign");
        }

        Participation participation = new Participation();
        participation.setPublisherId(publisherId);
        participation.setCampaignId(campaignId);
        participation.setCode(UUID.randomUUID().toString());
        Participation saved = participationRepository.save(participation);

        // US4 : le premier publisher de la campagne crée la ligne de budget
        if (!budgetRepository.existsById(campaignId)) {
            CampaignBudget budget = new CampaignBudget();
            budget.setCampaignId(campaignId);
            budget.setTotal(campaign.budget());
            budgetRepository.save(budget);
        }
        log.info("Publisher {} joined campaign {}", publisherId, campaignId);
        return mapper.toDto(saved, properties.linkBaseUrl() + "/r/" + saved.getCode());
    }
}