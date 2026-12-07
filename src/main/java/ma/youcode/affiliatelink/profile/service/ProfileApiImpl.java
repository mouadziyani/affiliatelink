package ma.youcode.affiliatelink.profile.service;

import lombok.RequiredArgsConstructor;
import ma.youcode.affiliatelink.profile.ProfileApi;
import ma.youcode.affiliatelink.profile.dto.request.AdvertiserReqDto;
import ma.youcode.affiliatelink.profile.dto.request.PublisherReqDto;
import ma.youcode.affiliatelink.profile.entity.Advertiser;
import ma.youcode.affiliatelink.profile.enums.ProfileStatue;
import ma.youcode.affiliatelink.profile.enums.PublisherNiche;
import ma.youcode.affiliatelink.profile.repository.AdvertiserRepository;
import ma.youcode.affiliatelink.profile.repository.ProfileRepository;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class ProfileApiImpl implements ProfileApi {
    private final AdvertiserRepository advertiserRepository;
    private final ProfileRepository profileRepository;
    private final AdvertiserServices advertiserServices;
    private final PublisherServices publisherServices;


    @Override
    public boolean isActiveAdvertiser(Long advertiserId) {
        return advertiserRepository.findById(advertiserId)
                .map(Advertiser::getStatus)
                .filter(status -> status == ProfileStatue.ACTIVE)
                .isPresent();
    }

    @Override
    public boolean isActive(Long profileId) {
        return profileRepository.findById(profileId)
                .map(p->p.getStatus()==ProfileStatue.ACTIVE)
                .orElse(false);
    }

    @Override
    public Long createAdvertiser(String email, String companyName, String sector, String website) {
        AdvertiserReqDto dto = new AdvertiserReqDto(email, companyName, sector, website);
        return advertiserServices.createAdvertiser(dto).id();
    }

    @Override
    public Long createPublisher(String email, String firstName, String lastName, String niche, String bio, String country) {
        PublisherReqDto dto = new PublisherReqDto(email, firstName,lastName, PublisherNiche.valueOf(niche),bio,country);
        return publisherServices.createPub(dto).id() ;
    }
}