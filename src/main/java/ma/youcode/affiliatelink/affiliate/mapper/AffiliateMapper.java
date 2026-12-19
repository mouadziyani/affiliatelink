package ma.youcode.affiliatelink.affiliate.mapper;

import ma.youcode.affiliatelink.affiliate.dto.response.CommissionResDto;
import ma.youcode.affiliatelink.affiliate.dto.response.ConversionResDto;
import ma.youcode.affiliatelink.affiliate.dto.response.ParticipationResDto;
import ma.youcode.affiliatelink.affiliate.entity.Commission;
import ma.youcode.affiliatelink.affiliate.entity.Conversion;
import ma.youcode.affiliatelink.affiliate.entity.Participation;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper(componentModel = "spring")
public interface AffiliateMapper {

    CommissionResDto toDto(Commission commission);

    ConversionResDto toDto(Conversion conversion);

    @Mapping(target = "affiliateLink", source = "affiliateLink")
    ParticipationResDto toDto(Participation participation, String affiliateLink);
}
