package ma.youcode.affiliatelink.profile.service;

import ma.youcode.affiliatelink.profile.ProfileSuspended;
import ma.youcode.affiliatelink.profile.dto.request.ProfileReqDto;
import ma.youcode.affiliatelink.profile.entity.Advertiser;
import ma.youcode.affiliatelink.profile.enums.ProfileStatue;
import ma.youcode.affiliatelink.profile.repository.ProfileRepository;
import ma.youcode.affiliatelink.shared.exception.ResourceNotFoundException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.ApplicationEventPublisher;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ProfileServicesTest {

    @Mock
    private ProfileRepository profileRepository;

    @Mock
    private ApplicationEventPublisher eventPublisher;

    @InjectMocks
    private ProfileServices profileServices;

    @Test
    void update_suspendingActiveProfile_publishesProfileSuspended() {
        Advertiser advertiser = Advertiser.builder().id(4L).email("ad@example.com")
                .status(ProfileStatue.ACTIVE).build();
        when(profileRepository.findById(4L)).thenReturn(Optional.of(advertiser));

        profileServices.update(4L, new ProfileReqDto(ProfileStatue.SUSPENDED));

        assertThat(advertiser.getStatus()).isEqualTo(ProfileStatue.SUSPENDED);
        verify(eventPublisher).publishEvent(new ProfileSuspended(4L));
    }

    @Test
    void update_unknownProfile_throwsNotFoundAndPublishesNothing() {
        when(profileRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> profileServices.update(99L, new ProfileReqDto(ProfileStatue.SUSPENDED)))
                .isInstanceOf(ResourceNotFoundException.class);

        verify(profileRepository, never()).save(any());
        verifyNoInteractions(eventPublisher);
    }
}
