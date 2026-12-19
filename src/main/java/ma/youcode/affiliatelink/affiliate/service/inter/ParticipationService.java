package ma.youcode.affiliatelink.affiliate.service.inter;

import ma.youcode.affiliatelink.affiliate.dto.response.ParticipationResDto;

public interface ParticipationService {
    ParticipationResDto join(Long publisherId, Long campaignId);
}
