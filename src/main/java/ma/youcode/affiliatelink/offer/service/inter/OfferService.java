package ma.youcode.affiliatelink.offer.service.inter;

import ma.youcode.affiliatelink.offer.dto.request.OfferReqDto;
import ma.youcode.affiliatelink.offer.dto.response.OfferResDto;
import ma.youcode.affiliatelink.offer.enums.OfferNiche;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

public interface OfferService {
    OfferResDto createOffer(Long advertiserId, OfferReqDto dto);
    Page<OfferResDto> search(OfferNiche niche, Long advertiserId, String tag, String keyword, Pageable pageable);
    OfferResDto getOfferById(Long id);
    OfferResDto updateOffer(Long id, Long advertiserId, OfferReqDto dto);
}
