package ma.youcode.affiliatelink.affiliate.service.inter;

import ma.youcode.affiliatelink.offer.CampaignInfo;
import java.math.BigDecimal;

public interface BudgetService {
    boolean reserve(CampaignInfo campaign, BigDecimal amount);
    void release(Long campaignId, BigDecimal amount);
}
