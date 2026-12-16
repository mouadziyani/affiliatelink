package ma.youcode.affiliatelink.affiliate.service;

import ma.youcode.affiliatelink.affiliate.dto.response.ParticipationResDto;
import ma.youcode.affiliatelink.affiliate.entity.CampaignBudget;
import ma.youcode.affiliatelink.affiliate.entity.Participation;
import ma.youcode.affiliatelink.affiliate.repository.CampaignBudgetRepository;
import ma.youcode.affiliatelink.affiliate.repository.ParticipationRepository;
import ma.youcode.affiliatelink.offer.CampaignInfo;
import ma.youcode.affiliatelink.offer.OfferApi;
import ma.youcode.affiliatelink.profile.ProfileApi;
import ma.youcode.affiliatelink.shared.exception.ConflictException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Service
public class ParticipationService {

    private final ParticipationRepository participationRepository;
    private final CampaignBudgetRepository budgetRepository;
    private final ProfileApi profileApi;
    private final OfferApi offerApi;
    private final String linkBaseUrl;

    public ParticipationService(ParticipationRepository participationRepository,
                                CampaignBudgetRepository budgetRepository,
                                ProfileApi profileApi,
                                OfferApi offerApi,
                                @Value("${affiliate.link-base-url}") String linkBaseUrl) {
        this.participationRepository = participationRepository;
        this.budgetRepository = budgetRepository;
        this.profileApi = profileApi;
        this.offerApi = offerApi;
        this.linkBaseUrl = linkBaseUrl;
    }

    @Transactional
    public ParticipationResDto join(Long publisherId, Long campaignId) {

        if (!profileApi.isActive(publisherId)) {
            throw new ConflictException("Publisher is not active");
        }

        CampaignInfo campaign = offerApi.getCampaign(campaignId);
        if (!campaign.isActive()) {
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

        return new ParticipationResDto(
                saved.getId(),
                saved.getPublisherId(),
                saved.getCampaignId(),
                linkBaseUrl + "/r/" + saved.getCode()
        );
    }
}