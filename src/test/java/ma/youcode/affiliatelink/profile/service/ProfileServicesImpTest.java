package ma.youcode.affiliatelink.profile.service;

import ma.youcode.affiliatelink.profile.ProfileSuspended;
import ma.youcode.affiliatelink.profile.dto.request.ProfileReqDto;
import ma.youcode.affiliatelink.profile.dto.response.ProfileResDto;
import ma.youcode.affiliatelink.profile.entity.Advertiser;
import ma.youcode.affiliatelink.profile.enums.ProfileStatue;
import ma.youcode.affiliatelink.profile.mapper.ProfileMapper;
import ma.youcode.affiliatelink.profile.repository.ProfileRepository;
import ma.youcode.affiliatelink.profile.service.impl.ProfileServicesImp;
import ma.youcode.affiliatelink.shared.exception.ResourceNotFoundException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mapstruct.factory.Mappers;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.ApplicationEventPublisher;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ProfileServicesImpTest {

    @Mock
    private ProfileRepository profileRepository;
    @Mock
    private ApplicationEventPublisher eventPublisher;
    @Spy
    private ProfileMapper mapper = Mappers.getMapper(ProfileMapper.class);

    @InjectMocks
    private ProfileServicesImp service;

    private Advertiser advertiser(ProfileStatue status) {
        return Advertiser.builder().id(4L).email("salma@brand.ma").status(status).build();
    }

    @Test
    void update_pendingToActive_activatesWithoutEvent() {
        when(profileRepository.findById(4L)).thenReturn(Optional.of(advertiser(ProfileStatue.PENDING)));

        ProfileResDto result = service.update(4L, new ProfileReqDto(ProfileStatue.ACTIVE));

        assertThat(result.statue()).isEqualTo(ProfileStatue.ACTIVE);
        verify(eventPublisher, never()).publishEvent(any(Object.class));
    }

    @Test
    void update_activeToSuspended_publishesProfileSuspended() {
        when(profileRepository.findById(4L)).thenReturn(Optional.of(advertiser(ProfileStatue.ACTIVE)));

        service.update(4L, new ProfileReqDto(ProfileStatue.SUSPENDED));

        verify(eventPublisher).publishEvent(new ProfileSuspended(4L));
    }

    @Test
    void update_forbiddenTransition_throwsAndSavesNothing() {
        when(profileRepository.findById(4L)).thenReturn(Optional.of(advertiser(ProfileStatue.PENDING)));

        assertThatThrownBy(() -> service.update(4L, new ProfileReqDto(ProfileStatue.SUSPENDED)))
                .isInstanceOf(IllegalStateException.class);
        verify(profileRepository, never()).save(any());
    }

    @Test
    void update_unknownProfile_throwsNotFound() {
        when(profileRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.update(99L, new ProfileReqDto(ProfileStatue.ACTIVE)))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    void getAll_returnsEveryProfile() {
        when(profileRepository.findAll()).thenReturn(List.of(advertiser(ProfileStatue.ACTIVE)));

        assertThat(service.getAll()).extracting(ProfileResDto::email).containsExactly("salma@brand.ma");
    }
}
