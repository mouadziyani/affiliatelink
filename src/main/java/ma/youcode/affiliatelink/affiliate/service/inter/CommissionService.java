package ma.youcode.affiliatelink.affiliate.service.inter;

import ma.youcode.affiliatelink.affiliate.dto.request.DecisionReqDto;
import ma.youcode.affiliatelink.affiliate.dto.response.CommissionResDto;
import ma.youcode.affiliatelink.affiliate.entity.Participation;
import ma.youcode.affiliatelink.offer.CampaignInfo;
import java.math.BigDecimal;
import java.util.UUID;

public interface CommissionService {
    boolean create(CampaignInfo campaign, Participation participation, BigDecimal amount, Long conversionId, UUID clickId);
    CommissionResDto decide(Long advertiserId, Long commissionId, DecisionReqDto request);
}
