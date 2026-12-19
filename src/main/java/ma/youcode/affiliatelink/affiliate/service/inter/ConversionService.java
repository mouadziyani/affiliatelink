package ma.youcode.affiliatelink.affiliate.service.inter;

import ma.youcode.affiliatelink.affiliate.dto.request.PostbackReqDto;
import ma.youcode.affiliatelink.affiliate.dto.response.PostbackResult;

public interface ConversionService {
    PostbackResult declare(Long advertiserId, PostbackReqDto request);
}