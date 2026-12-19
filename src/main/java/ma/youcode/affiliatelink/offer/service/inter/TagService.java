package ma.youcode.affiliatelink.offer.service.inter;

import ma.youcode.affiliatelink.offer.dto.request.TagReqDto;
import ma.youcode.affiliatelink.offer.dto.response.TagResDto;
import java.util.List;

public interface TagService {
    TagResDto create(TagReqDto dto);
    List<TagResDto> getAll();
}