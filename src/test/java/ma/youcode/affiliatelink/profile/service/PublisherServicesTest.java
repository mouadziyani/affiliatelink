package ma.youcode.affiliatelink.profile.service;

import ma.youcode.affiliatelink.profile.dto.request.PublisherReqDto;
import ma.youcode.affiliatelink.profile.dto.response.PublisherResDto;
import ma.youcode.affiliatelink.profile.entity.Publisher;
import ma.youcode.affiliatelink.profile.enums.ProfileStatue;
import ma.youcode.affiliatelink.profile.enums.PublisherNiche;
import ma.youcode.affiliatelink.profile.repository.PublisherRepository;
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
class PublisherServicesTest {

    @Mock
    private PublisherRepository publisherRepository;

    @InjectMocks
    private PublisherServices publisherServices;

    private final PublisherReqDto request =
            new PublisherReqDto("pub@example.com", "Sara", "Ali", PublisherNiche.TECH, "Tech blog", "MA");

    @Test
    void createPub_withNewEmail_createsPendingProfile() {
        when(publisherRepository.existsByEmail("pub@example.com")).thenReturn(false);
        when(publisherRepository.save(any(Publisher.class))).thenAnswer(call -> call.getArgument(0));

        PublisherResDto response = publisherServices.createPub(request);

        assertThat(response.statue()).isEqualTo(ProfileStatue.PENDING);
        assertThat(response.firstName()).isEqualTo("Sara");
    }

    @Test
    void createPub_withExistingEmail_throwsConflictAndSavesNothing() {
        when(publisherRepository.existsByEmail("pub@example.com")).thenReturn(true);

        assertThatThrownBy(() -> publisherServices.createPub(request))
                .isInstanceOf(ConflictException.class);

        verify(publisherRepository, never()).save(any());
    }
}
