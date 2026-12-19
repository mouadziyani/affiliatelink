package ma.youcode.affiliatelink.profile.service;

import ma.youcode.affiliatelink.profile.dto.request.AdvertiserReqDto;
import ma.youcode.affiliatelink.profile.dto.response.AdvertiserResDto;
import ma.youcode.affiliatelink.profile.entity.Advertiser;
import ma.youcode.affiliatelink.profile.enums.ProfileStatue;
import ma.youcode.affiliatelink.profile.mapper.ProfileMapper;
import ma.youcode.affiliatelink.profile.repository.AdvertiserRepository;
import ma.youcode.affiliatelink.profile.repository.ProfileRepository;
import ma.youcode.affiliatelink.profile.service.impl.AdvertiserServicesImp;
import ma.youcode.affiliatelink.shared.exception.ConflictException;
import ma.youcode.affiliatelink.shared.exception.ResourceNotFoundException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mapstruct.factory.Mappers;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AdvertiserServicesImpTest {

    @Mock
    private AdvertiserRepository advertiserRepository;
    @Mock
    private ProfileRepository profileRepository;
    @Spy
    private ProfileMapper mapper = Mappers.getMapper(ProfileMapper.class);

    @InjectMocks
    private AdvertiserServicesImp service;

    private final AdvertiserReqDto request =
            new AdvertiserReqDto("salma@brand.ma", "Brand", "beauty", "https://brand.ma");

    private Advertiser advertiser(Long id) {
        return Advertiser.builder().id(id).email("salma@brand.ma").companyName("Brand")
                .sector("beauty").website("https://brand.ma").status(ProfileStatue.PENDING).build();
    }

    @Test
    void createAdvertiser_newEmail_returnsPendingAdvertiser() {
        when(profileRepository.existsByEmail("salma@brand.ma")).thenReturn(false);
        when(advertiserRepository.save(any(Advertiser.class))).thenAnswer(call -> call.getArgument(0));

        AdvertiserResDto result = service.createAdvertiser(request);

        assertThat(result.email()).isEqualTo("salma@brand.ma");
        assertThat(result.companyName()).isEqualTo("Brand");
        assertThat(result.statue()).isEqualTo(ProfileStatue.PENDING);
    }

    @Test
    void createAdvertiser_emailAlreadyUsed_throwsConflict() {
        when(profileRepository.existsByEmail("salma@brand.ma")).thenReturn(true);

        assertThatThrownBy(() -> service.createAdvertiser(request)).isInstanceOf(ConflictException.class);
        verify(advertiserRepository, never()).save(any());
    }

    @Test
    void getAllAdvertisers_returnsEveryAdvertiser() {
        when(advertiserRepository.findAll()).thenReturn(List.of(advertiser(1L), advertiser(2L)));

        assertThat(service.getAllAdvertisers()).hasSize(2);
    }

    @Test
    void getAdvertiserById_existing_returnsIt() {
        when(advertiserRepository.findById(1L)).thenReturn(Optional.of(advertiser(1L)));

        assertThat(service.getAdvertiserById(1L).id()).isEqualTo(1L);
    }

    @Test
    void getAdvertiserById_unknown_throwsNotFound() {
        when(advertiserRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.getAdvertiserById(99L)).isInstanceOf(ResourceNotFoundException.class);
    }
}
