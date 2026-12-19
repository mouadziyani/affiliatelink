package ma.youcode.affiliatelink.profile.service.inter;

import ma.youcode.affiliatelink.profile.dto.request.ProfileReqDto;
import ma.youcode.affiliatelink.profile.dto.response.ProfileResDto;
import java.util.List;

public interface ProfileService {
    ProfileResDto update(Long id, ProfileReqDto dto);
    List<ProfileResDto> getAll();
}