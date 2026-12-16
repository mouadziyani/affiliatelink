package ma.youcode.affiliatelink.affiliate.service;

import lombok.RequiredArgsConstructor;
import ma.youcode.affiliatelink.affiliate.dto.response.CampaignStatsDto;
import ma.youcode.affiliatelink.affiliate.dto.response.CommissionResDto;
import ma.youcode.affiliatelink.affiliate.dto.response.ParticipationStatsDto;
import ma.youcode.affiliatelink.affiliate.entity.CampaignBudget;
import ma.youcode.affiliatelink.affiliate.entity.Participation;
import ma.youcode.affiliatelink.affiliate.enums.CommissionStatus;
import ma.youcode.affiliatelink.affiliate.repository.CampaignBudgetRepository;
import ma.youcode.affiliatelink.affiliate.repository.ClickRepository;
import ma.youcode.affiliatelink.affiliate.repository.CommissionRepository;
import ma.youcode.affiliatelink.affiliate.repository.ConversionRepository;
import ma.youcode.affiliatelink.affiliate.repository.ParticipationRepository;
import ma.youcode.affiliatelink.offer.CampaignInfo;
import ma.youcode.affiliatelink.offer.OfferApi;
import ma.youcode.affiliatelink.security.CurrentUser;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class DashboardService {

    private final ParticipationRepository participationRepository;
    private final ClickRepository clickRepository;
    private final ConversionRepository conversionRepository;
    private final CommissionRepository commissionRepository;
    private final CampaignBudgetRepository budgetRepository;
    private final OfferApi offerApi;

    // le publisher voit chacune de ses participations
    public Page<ParticipationStatsDto> publisherStats(Long publisherId, Pageable pageable) {
        return participationRepository.findByPublisherId(publisherId, pageable)
                .map(this::participationStats);
    }

    // l'advertiser voit chacune de ses campagnes
    public Page<CampaignStatsDto> advertiserStats(Long advertiserId, Pageable pageable) {
        return offerApi.getCampaignsOfAdvertiser(advertiserId, pageable)
                .map(this::campaignStats);
    }

    // une seule campagne, seulement la sienne (Karim -> 403)
    public CampaignStatsDto campaignStats(Long advertiserId, Long campaignId) {
        CampaignInfo campaign = offerApi.getCampaign(campaignId);
        if (!campaign.advertiserId().equals(advertiserId)) {
            throw new AccessDeniedException("Not your campaign");
        }
        return campaignStats(campaign);
    }

    // la liste des commissions de l'utilisateur connecté
    public Page<CommissionResDto> commissions(CurrentUser user, Pageable pageable) {
        if (user.role().equals("PUBLISHER")) {
            return commissionRepository.findByPublisherId(user.profileId(), pageable)
                    .map(CommissionService::toDto);
        }
        if (user.role().equals("ADVERTISER")) {
            return commissionRepository.findByAdvertiserId(user.profileId(), pageable)
                    .map(CommissionService::toDto);
        }
        throw new AccessDeniedException("Only publishers and advertisers have commissions");
    }

    private ParticipationStatsDto participationStats(Participation p) {
        Long id = p.getId();
        return new ParticipationStatsDto(
                id,
                p.getCampaignId(),
                clickRepository.countByParticipationIdAndBillable(id, true),
                clickRepository.countByParticipationIdAndBillable(id, false),
                conversionRepository.countByParticipationId(id),
                orZero(commissionRepository.sumByParticipation(id, CommissionStatus.EN_ATTENTE)),
                orZero(commissionRepository.sumByParticipation(id, CommissionStatus.VALIDEE)),
                orZero(commissionRepository.sumByParticipation(id, CommissionStatus.REFUSEE))
        );
    }

    private CampaignStatsDto campaignStats(CampaignInfo campaign) {
        Long id = campaign.id();
        BigDecimal engaged = budgetRepository.findById(id)
                .map(CampaignBudget::getEngaged)
                .orElse(BigDecimal.ZERO);
        return new CampaignStatsDto(
                id,
                campaign.status(),
                clickRepository.countByCampaignIdAndBillable(id, true),
                clickRepository.countByCampaignIdAndBillable(id, false),
                conversionRepository.countByCampaignId(id),
                orZero(commissionRepository.sumByCampaign(id, CommissionStatus.EN_ATTENTE)),
                orZero(commissionRepository.sumByCampaign(id, CommissionStatus.VALIDEE)),
                orZero(commissionRepository.sumByCampaign(id, CommissionStatus.REFUSEE)),
                engaged,
                campaign.budget()
        );
    }

    // sum(...) renvoie null quand il n'y a aucune commission
    private BigDecimal orZero(BigDecimal value) {
        return value == null ? BigDecimal.ZERO : value;
    }
}