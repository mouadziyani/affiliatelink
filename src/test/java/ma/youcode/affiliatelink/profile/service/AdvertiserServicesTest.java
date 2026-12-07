package ma.youcode.affiliatelink.profile.service;

import ma.youcode.affiliatelink.profile.dto.request.AdvertiserReqDto;
import ma.youcode.affiliatelink.profile.dto.response.AdvertiserResDto;
import ma.youcode.affiliatelink.profile.entity.Advertiser;
import ma.youcode.affiliatelink.profile.enums.ProfileStatue;
import ma.youcode.affiliatelink.profile.repository.AdvertiserRepository;
import ma.youcode.affiliatelink.shared.exception.ConflictException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AdvertiserServicesTest {

    @Mock
    private AdvertiserRepository advertiserRepository;

    @InjectMocks
    private AdvertiserServices advertiserServices;

    private final AdvertiserReqDto request =
            new AdvertiserReqDto("brand@example.com", "Brand", "retail", "https://brand.com");

    @Test
    void createAdvertiser_withNewEmail_createsPendingProfile() {
        when(advertiserRepository.existsByEmail("brand@example.com")).thenReturn(false);
        when(advertiserRepository.save(any(Advertiser.class))).thenAnswer(call -> call.getArgument(0));

        AdvertiserResDto response = advertiserServices.createAdvertiser(request);

        assertThat(response.statue()).isEqualTo(ProfileStatue.PENDING);
        assertThat(response.email()).isEqualTo("brand@example.com");
    }

    @Test
    void createAdvertiser_withExistingEmail_throwsConflictAndSavesNothing() {
        when(advertiserRepository.existsByEmail("brand@example.com")).thenReturn(true);

        assertThatThrownBy(() -> advertiserServices.createAdvertiser(request))
                .isInstanceOf(ConflictException.class)
                .hasMessage("Email is already in use");

        verify(advertiserRepository, never()).save(any());
    }
}
