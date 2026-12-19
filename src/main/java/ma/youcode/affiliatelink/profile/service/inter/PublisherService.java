package ma.youcode.affiliatelink.profile.service.inter;

import ma.youcode.affiliatelink.profile.dto.request.PublisherReqDto;
import ma.youcode.affiliatelink.profile.dto.response.PublisherResDto;
import java.util.List;

public interface PublisherService {
    PublisherResDto createPub(PublisherReqDto dto);
    List<PublisherResDto> getAllPublisher();
    PublisherResDto getPublisherById(Long id);
}