package ma.youcode.affiliatelink.profile.service.inter;

import ma.youcode.affiliatelink.profile.dto.request.AdvertiserReqDto;
import ma.youcode.affiliatelink.profile.dto.response.AdvertiserResDto;
import java.util.List;

public interface AdvertiserService {
    AdvertiserResDto createAdvertiser(AdvertiserReqDto dto);
    List<AdvertiserResDto> getAllAdvertisers();
    AdvertiserResDto getAdvertiserById(Long id);
}