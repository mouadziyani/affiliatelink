package ma.youcode.affiliatelink.offer.mapper;

import ma.youcode.affiliatelink.offer.dto.request.CampaignReqDto;
import ma.youcode.affiliatelink.offer.dto.request.OfferReqDto;
import ma.youcode.affiliatelink.offer.dto.response.CampaignResDto;
import ma.youcode.affiliatelink.offer.dto.response.OfferResDto;
import ma.youcode.affiliatelink.offer.dto.response.TagResDto;
import ma.youcode.affiliatelink.offer.entity.Campaign;
import ma.youcode.affiliatelink.offer.entity.Offer;
import ma.youcode.affiliatelink.offer.entity.Tag;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingTarget;

import java.util.List;
import java.util.Set;

@Mapper(componentModel = "spring")
public interface OfferMapper {

    // ---- Offer ----
    @Mapping(target = "id", ignore = true)
    @Mapping(target = "advertiserId", ignore = true)
    @Mapping(target = "createdAt", ignore = true)
    @Mapping(target = "tags", ignore = true)
    @Mapping(target = "campaigns", ignore = true)
    Offer toEntity(OfferReqDto dto);

    @Mapping(target = "id", ignore = true)
    @Mapping(target = "advertiserId", ignore = true)
    @Mapping(target = "createdAt", ignore = true)
    @Mapping(target = "tags", ignore = true)
    @Mapping(target = "campaigns", ignore = true)
    void updateEntity(OfferReqDto dto, @MappingTarget Offer offer);

    OfferResDto toDto(Offer offer);

    default List<String> tagNames(Set<Tag> tags) {
        return tags.stream().map(Tag::getName).sorted().toList();
    }

    Campaign toEntity(CampaignReqDto dto);

    @Mapping(target = "offerId", source = "offer.id")
    CampaignResDto toDto(Campaign campaign);

    List<CampaignResDto> toCampaignDtos(List<Campaign> campaigns);

    TagResDto toDto(Tag tag);

    List<TagResDto> toTagDtos(List<Tag> tags);
}
