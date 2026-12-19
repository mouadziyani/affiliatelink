package ma.youcode.affiliatelink.profile.controller;

import ma.youcode.affiliatelink.profile.dto.request.AdvertiserReqDto;
import ma.youcode.affiliatelink.profile.dto.request.ProfileReqDto;
import ma.youcode.affiliatelink.profile.dto.request.PublisherReqDto;
import ma.youcode.affiliatelink.profile.dto.response.AdvertiserResDto;
import ma.youcode.affiliatelink.profile.dto.response.PublisherResDto;
import ma.youcode.affiliatelink.profile.enums.ProfileStatue;
import ma.youcode.affiliatelink.profile.enums.PublisherNiche;
import ma.youcode.affiliatelink.profile.service.inter.AdvertiserService;
import ma.youcode.affiliatelink.profile.service.inter.ProfileService;
import ma.youcode.affiliatelink.profile.service.inter.PublisherService;
import ma.youcode.affiliatelink.shared.exception.ResourceNotFoundException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

// les contrôleurs sont appelés directement : on vérifie le statut HTTP et la délégation au service
@ExtendWith(MockitoExtension.class)
class ProfileControllersTest {

    @Mock
    private AdvertiserService advertiserService;
    @Mock
    private PublisherService publisherService;
    @Mock
    private ProfileService profileService;

    @Test
    void createAdvertiser_returns201() {
        AdvertiserReqDto request = new AdvertiserReqDto("a@b.ma", "Brand", "beauty", "https://b.ma");
        when(advertiserService.createAdvertiser(request)).thenReturn(AdvertiserResDto.builder().id(1L).build());

        ResponseEntity<AdvertiserResDto> response = new AdvertiserController(advertiserService).createAdvertiser(request);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        assertThat(response.getBody().id()).isEqualTo(1L);
    }

    @Test
    void getAdvertisers_returns200WithList() {
        when(advertiserService.getAllAdvertisers()).thenReturn(List.of(AdvertiserResDto.builder().id(1L).build()));

        assertThat(new AdvertiserController(advertiserService).getAllAdvertiser().getStatusCode()).isEqualTo(HttpStatus.OK);
    }

    @Test
    void getAdvertiserById_unknown_propagatesNotFound() {
        when(advertiserService.getAdvertiserById(9L)).thenThrow(new ResourceNotFoundException("Advertiser not found"));

        assertThatThrownBy(() -> new AdvertiserController(advertiserService).getAllById(9L))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    void createPublisher_returns201() {
        PublisherReqDto request = new PublisherReqDto("n@p.ma", "Nora", "Alami", PublisherNiche.BEAUTY, "bio", "MA");
        when(publisherService.createPub(request)).thenReturn(PublisherResDto.builder().id(2L).build());

        assertThat(new PublisherController(publisherService).createPublisher(request).getStatusCode())
                .isEqualTo(HttpStatus.CREATED);
    }

    @Test
    void getPublishers_returns200() {
        when(publisherService.getAllPublisher()).thenReturn(List.of());
        when(publisherService.getPublisherById(2L)).thenReturn(PublisherResDto.builder().id(2L).build());
        PublisherController controller = new PublisherController(publisherService);

        assertThat(controller.getAllPublisher().getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(controller.getPublisherById(2L).getBody().id()).isEqualTo(2L);
    }

    @Test
    void admin_updateStatus_returns204() {
        ProfileReqDto request = new ProfileReqDto(ProfileStatue.ACTIVE);
        AdminProfileController controller = new AdminProfileController(profileService);

        assertThat(controller.updateStatues(4L, request).getStatusCode()).isEqualTo(HttpStatus.NO_CONTENT);
        verify(profileService).update(4L, request);
    }

    @Test
    void admin_getAllProfiles_returns200() {
        when(profileService.getAll()).thenReturn(List.of());

        assertThat(new AdminProfileController(profileService).getAllProfiles().getStatusCode()).isEqualTo(HttpStatus.OK);
    }
}
