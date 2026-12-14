package ma.youcode.affiliatelink.affiliate.service;

import lombok.RequiredArgsConstructor;
import ma.youcode.affiliatelink.affiliate.entity.Commission;
import ma.youcode.affiliatelink.affiliate.entity.Participation;
import ma.youcode.affiliatelink.affiliate.repository.CommissionRepository;
import ma.youcode.affiliatelink.offer.CampaignInfo;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class CommissionService {

    private final CommissionRepository commissionRepository;
    private final BudgetService budgetService;

    // crée une commission EN_ATTENTE. Renvoie false si le budget est épuisé.
    @Transactional
    public boolean create(CampaignInfo campaign, Participation participation, BigDecimal amount,
                          Long conversionId, UUID clickId) {
        if (!budgetService.reserve(campaign, amount)) {
            return false;
        }
        Commission commission = new Commission();
        commission.setParticipationId(participation.getId());
        commission.setCampaignId(campaign.id());
        commission.setPublisherId(participation.getPublisherId());
        commission.setAdvertiserId(campaign.advertiserId());
        commission.setConversionId(conversionId);
        commission.setClickId(clickId);
        commission.setAmount(amount);
        commissionRepository.save(commission);
        return true;
    }
}