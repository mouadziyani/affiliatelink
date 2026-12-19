package ma.youcode.affiliatelink.offer.service;

import ma.youcode.affiliatelink.offer.dto.response.OfferResDto;
import ma.youcode.affiliatelink.offer.entity.Offer;
import ma.youcode.affiliatelink.offer.entity.Tag;
import ma.youcode.affiliatelink.offer.mapper.OfferMapper;
import ma.youcode.affiliatelink.offer.repository.OfferRepository;
import ma.youcode.affiliatelink.offer.repository.TagRepository;
import ma.youcode.affiliatelink.offer.service.impl.OfferServicesImp;
import ma.youcode.affiliatelink.profile.AdvertiserApi;
import ma.youcode.affiliatelink.shared.exception.ConflictException;
import ma.youcode.affiliatelink.shared.exception.ResourceNotFoundException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mapstruct.factory.Mappers;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.security.access.AccessDeniedException;

import java.util.List;
import java.util.Optional;

import static ma.youcode.affiliatelink.offer.service.OfferTestData.KARIM;
import static ma.youcode.affiliatelink.offer.service.OfferTestData.SALMA;
import static ma.youcode.affiliatelink.offer.service.OfferTestData.offer;
import static ma.youcode.affiliatelink.offer.service.OfferTestData.offerRequest;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class OfferServicesImpTest {

    @Mock
    private OfferRepository offerRepository;
    @Mock
    private TagRepository tagRepository;
    @Mock
    private AdvertiserApi advertiserApi;
    @Spy
    private OfferMapper mapper = Mappers.getMapper(OfferMapper.class);

    @InjectMocks
    private OfferServicesImp service;

    private void salmaIsActive() {
        when(advertiserApi.existsById(SALMA)).thenReturn(true);
        when(advertiserApi.isActive(SALMA)).thenReturn(true);
    }

    @Test
    void createOffer_activeAdvertiser_savesOfferWithNormalizedTags() {
        salmaIsActive();
        when(offerRepository.existsByAdvertiserIdAndTitle(SALMA, "Sérum")).thenReturn(false);
        when(tagRepository.findByName("beauty")).thenReturn(Optional.empty());
        when(tagRepository.save(any(Tag.class))).thenAnswer(call -> call.getArgument(0));
        when(offerRepository.save(any(Offer.class))).thenAnswer(call -> call.getArgument(0));

        OfferResDto result = service.createOffer(SALMA, offerRequest(List.of(" Beauty ", "BEAUTY")));

        assertThat(result.advertiserId()).isEqualTo(SALMA);
        assertThat(result.tags()).containsExactly("beauty");
    }

    @Test
    void createOffer_inactiveAdvertiser_throwsConflict() {
        when(advertiserApi.existsById(SALMA)).thenReturn(true);
        when(advertiserApi.isActive(SALMA)).thenReturn(false);

        assertThatThrownBy(() -> service.createOffer(SALMA, offerRequest(null))).isInstanceOf(ConflictException.class);
        verify(offerRepository, never()).save(any());
    }

    @Test
    void createOffer_unknownAdvertiser_throwsNotFound() {
        when(advertiserApi.existsById(SALMA)).thenReturn(false);

        assertThatThrownBy(() -> service.createOffer(SALMA, offerRequest(null)))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    void createOffer_duplicateTitle_throwsConflict() {
        salmaIsActive();
        when(offerRepository.existsByAdvertiserIdAndTitle(SALMA, "Sérum")).thenReturn(true);

        assertThatThrownBy(() -> service.createOffer(SALMA, offerRequest(null))).isInstanceOf(ConflictException.class);
    }

    @Test
    void search_normalizesTagAndKeyword() {
        PageRequest page = PageRequest.of(0, 10);
        when(offerRepository.search(null, null, "beauty", "sérum", page))
                .thenReturn(new PageImpl<>(List.of(offer(1L, SALMA))));

        assertThat(service.search(null, null, " BEAUTY ", " sérum ", page).getContent()).hasSize(1);
    }

    @Test
    void search_blankFilters_becomeNull() {
        PageRequest page = PageRequest.of(0, 10);
        when(offerRepository.search(null, null, null, null, page)).thenReturn(new PageImpl<>(List.of()));

        assertThat(service.search(null, null, " ", "", page).getContent()).isEmpty();
    }

    @Test
    void getOfferById_existing_returnsIt() {
        when(offerRepository.findById(1L)).thenReturn(Optional.of(offer(1L, SALMA)));

        assertThat(service.getOfferById(1L).title()).isEqualTo("Sérum");
    }

    @Test
    void getOfferById_unknown_throwsNotFound() {
        when(offerRepository.findById(9L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.getOfferById(9L)).isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    void updateOffer_owner_updatesOffer() {
        Offer existing = offer(1L, SALMA);
        when(offerRepository.findById(1L)).thenReturn(Optional.of(existing));
        salmaIsActive();
        when(offerRepository.existsByAdvertiserIdAndTitleAndIdNot(SALMA, "Sérum", 1L)).thenReturn(false);
        when(offerRepository.save(existing)).thenReturn(existing);

        assertThat(service.updateOffer(1L, SALMA, offerRequest(null)).id()).isEqualTo(1L);
    }

    @Test
    void updateOffer_otherAdvertiser_isForbidden() {
        when(offerRepository.findById(1L)).thenReturn(Optional.of(offer(1L, SALMA)));

        assertThatThrownBy(() -> service.updateOffer(1L, KARIM, offerRequest(null)))
                .isInstanceOf(AccessDeniedException.class);
        verify(offerRepository, never()).save(any());
    }
}
