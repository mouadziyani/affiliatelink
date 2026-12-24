package ma.youcode.affiliatelink.profile.mapper;

import ma.youcode.affiliatelink.profile.dto.request.AdvertiserReqDto;
import ma.youcode.affiliatelink.profile.dto.request.PublisherReqDto;
import ma.youcode.affiliatelink.profile.dto.response.AdvertiserResDto;
import ma.youcode.affiliatelink.profile.dto.response.ProfileResDto;
import ma.youcode.affiliatelink.profile.dto.response.PublisherResDto;
import ma.youcode.affiliatelink.profile.entity.Advertiser;
import ma.youcode.affiliatelink.profile.entity.Profile;
import ma.youcode.affiliatelink.profile.entity.Publisher;
import org.mapstruct.Builder;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

import java.util.List;

@Mapper(componentModel = "spring", builder = @Builder(disableBuilder = true))
public interface ProfileMapper {
    @Mapping(target = "id", ignore = true)
    @Mapping(target = "status", ignore = true)
    @Mapping(target = "createdAt", ignore = true)
    Advertiser toEntity(AdvertiserReqDto dto);

    @Mapping(target = "id", ignore = true)
    @Mapping(target = "status", ignore = true)
    @Mapping(target = "createdAt", ignore = true)
    Publisher toEntity(PublisherReqDto dto);

    @Mapping(target = "statue", source = "status")
    AdvertiserResDto toDto(Advertiser advertiser);

    @Mapping(target = "statue", source = "status")
    PublisherResDto toDto(Publisher publisher);

    @Mapping(target = "statue", source = "status")
    ProfileResDto toDto(Profile profile);

    List<AdvertiserResDto> toAdvertiserDtos(List<Advertiser> advertisers);

    List<PublisherResDto> toPublisherDtos(List<Publisher> publishers);

    List<ProfileResDto> toProfileDtos(List<Profile> profiles);
}