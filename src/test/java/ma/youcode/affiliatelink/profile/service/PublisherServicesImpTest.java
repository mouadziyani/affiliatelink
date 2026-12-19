package ma.youcode.affiliatelink.profile.service;

import ma.youcode.affiliatelink.profile.dto.request.PublisherReqDto;
import ma.youcode.affiliatelink.profile.dto.response.PublisherResDto;
import ma.youcode.affiliatelink.profile.entity.Publisher;
import ma.youcode.affiliatelink.profile.enums.ProfileStatue;
import ma.youcode.affiliatelink.profile.enums.PublisherNiche;
import ma.youcode.affiliatelink.profile.mapper.ProfileMapper;
import ma.youcode.affiliatelink.profile.repository.ProfileRepository;
import ma.youcode.affiliatelink.profile.repository.PublisherRepository;
import ma.youcode.affiliatelink.profile.service.impl.PublisherServicesImp;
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
class PublisherServicesImpTest {

    @Mock
    private PublisherRepository publisherRepository;
    @Mock
    private ProfileRepository profileRepository;
    @Spy
    private ProfileMapper mapper = Mappers.getMapper(ProfileMapper.class);

    @InjectMocks
    private PublisherServicesImp service;

    private final PublisherReqDto request = new PublisherReqDto(
            "nora@pub.ma", "Nora", "Alami", PublisherNiche.BEAUTY, "Beauty blogger", "Morocco");

    private Publisher publisher(Long id) {
        return Publisher.builder().id(id).email("nora@pub.ma").firstName("Nora").lastName("Alami")
                .niche(PublisherNiche.BEAUTY).bio("bio").country("Morocco").status(ProfileStatue.PENDING).build();
    }

    @Test
    void createPub_newEmail_returnsPendingPublisher() {
        when(profileRepository.existsByEmail("nora@pub.ma")).thenReturn(false);
        when(publisherRepository.save(any(Publisher.class))).thenAnswer(call -> call.getArgument(0));

        PublisherResDto result = service.createPub(request);

        assertThat(result.email()).isEqualTo("nora@pub.ma");
        assertThat(result.niche()).isEqualTo(PublisherNiche.BEAUTY);
        assertThat(result.statue()).isEqualTo(ProfileStatue.PENDING);
    }

    @Test
    void createPub_emailAlreadyUsed_throwsConflict() {
        when(profileRepository.existsByEmail("nora@pub.ma")).thenReturn(true);

        assertThatThrownBy(() -> service.createPub(request)).isInstanceOf(ConflictException.class);
        verify(publisherRepository, never()).save(any());
    }

    @Test
    void getAllPublisher_returnsEveryPublisher() {
        when(publisherRepository.findAll()).thenReturn(List.of(publisher(1L)));

        assertThat(service.getAllPublisher()).hasSize(1);
    }

    @Test
    void getPublisherById_existing_returnsIt() {
        when(publisherRepository.findById(1L)).thenReturn(Optional.of(publisher(1L)));

        assertThat(service.getPublisherById(1L).firstName()).isEqualTo("Nora");
    }

    @Test
    void getPublisherById_unknown_throwsNotFound() {
        when(publisherRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.getPublisherById(99L)).isInstanceOf(ResourceNotFoundException.class);
    }
}
