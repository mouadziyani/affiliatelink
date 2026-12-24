package ma.youcode.affiliatelink.profile.service;

import ma.youcode.affiliatelink.profile.dto.request.AdvertiserReqDto;
import ma.youcode.affiliatelink.profile.dto.request.PublisherReqDto;
import ma.youcode.affiliatelink.profile.dto.response.AdvertiserResDto;
import ma.youcode.affiliatelink.profile.dto.response.PublisherResDto;
import ma.youcode.affiliatelink.profile.entity.Advertiser;
import ma.youcode.affiliatelink.profile.enums.ProfileStatue;
import ma.youcode.affiliatelink.profile.enums.PublisherNiche;
import ma.youcode.affiliatelink.profile.repository.AdvertiserRepository;
import ma.youcode.affiliatelink.profile.repository.ProfileRepository;
import ma.youcode.affiliatelink.profile.service.impl.ProfileApiImpl;
import ma.youcode.affiliatelink.profile.service.inter.AdvertiserService;
import ma.youcode.affiliatelink.profile.service.inter.PublisherService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ProfileApiImplTest {

    @Mock
    private AdvertiserRepository advertiserRepository;
    @Mock
    private ProfileRepository profileRepository;
    @Mock
    private AdvertiserService advertiserService;
    @Mock
    private PublisherService publisherService;

    @InjectMocks
    private ProfileApiImpl profileApi;

    private Advertiser advertiser(ProfileStatue status) {
        return Advertiser.builder().id(1L).status(status).build();
    }

    @Test
    void isActiveAdvertiser_active_returnsTrue() {
        when(advertiserRepository.findById(1L)).thenReturn(Optional.of(advertiser(ProfileStatue.ACTIVE)));

        assertThat(profileApi.isActiveAdvertiser(1L)).isTrue();
    }

    @Test
    void isActiveAdvertiser_suspended_returnsFalse() {
        when(advertiserRepository.findById(1L)).thenReturn(Optional.of(advertiser(ProfileStatue.SUSPENDED)));

        assertThat(profileApi.isActiveAdvertiser(1L)).isFalse();
    }

    @Test
    void isActive_activeProfile_returnsTrue() {
        when(profileRepository.findById(1L)).thenReturn(Optional.of(advertiser(ProfileStatue.ACTIVE)));

        assertThat(profileApi.isActive(1L)).isTrue();
    }

    @Test
    void isActive_unknownProfile_returnsFalse() {
        when(profileRepository.findById(9L)).thenReturn(Optional.empty());

        assertThat(profileApi.isActive(9L)).isFalse();
    }

    @Test
    void createAdvertiser_returnsNewProfileId() {
        when(advertiserService.createAdvertiser(any(AdvertiserReqDto.class)))
                .thenReturn(AdvertiserResDto.builder().id(10L).build());

        assertThat(profileApi.createAdvertiser("a@b.ma", "Brand", "beauty", "https://b.ma")).isEqualTo(10L);
    }

    @Test
    void createPublisher_returnsNewProfileId() {
        when(publisherService.createPub(any(PublisherReqDto.class)))
                .thenReturn(PublisherResDto.builder().id(20L).niche(PublisherNiche.TECH).build());

        assertThat(profileApi.createPublisher("n@p.ma", "Nora", "Alami", "TECH", "bio", "Morocco")).isEqualTo(20L);
    }

    @Test
    void createPublisher_unknownNiche_throws() {
        assertThatThrownBy(() -> profileApi.createPublisher("n@p.ma", "Nora", "Alami", "COOKING", "bio", "MA"))
                .isInstanceOf(IllegalArgumentException.class);
    }
}
