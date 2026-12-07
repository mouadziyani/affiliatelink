package ma.youcode.affiliatelink.offer.service;

import ma.youcode.affiliatelink.offer.dto.request.OfferReqDto;
import ma.youcode.affiliatelink.offer.dto.response.OfferResDto;
import ma.youcode.affiliatelink.offer.entity.Offer;
import ma.youcode.affiliatelink.offer.entity.Tag;
import ma.youcode.affiliatelink.offer.enums.OfferNiche;
import ma.youcode.affiliatelink.offer.repository.OfferRepository;
import ma.youcode.affiliatelink.offer.repository.TagRepository;
import ma.youcode.affiliatelink.profile.AdvertiserApi;
import ma.youcode.affiliatelink.shared.exception.ConflictException;
import ma.youcode.affiliatelink.shared.exception.ResourceNotFoundException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class OfferServicesTest {

    @Mock
    private OfferRepository offerRepository;

    @Mock
    private TagRepository tagRepository;

    @Mock
    private AdvertiserApi advertiserApi;

    @InjectMocks
    private OfferServices offerServices;

    private OfferReqDto request(List<String> tags) {
        return new OfferReqDto(7L, "Laptop", "Description", "https://example.com", OfferNiche.TECH, tags);
    }

    @Test
    void createOffer_activeAdvertiser_savesOfferWithLowercaseUniqueSharedTags() {
        when(advertiserApi.existsById(7L)).thenReturn(true);
        when(advertiserApi.isActive(7L)).thenReturn(true);
        when(tagRepository.findByName("tech")).thenReturn(Optional.empty());
        when(tagRepository.findByName("sale")).thenReturn(Optional.of(new Tag("sale")));
        when(tagRepository.save(any(Tag.class))).thenAnswer(call -> call.getArgument(0));
        when(offerRepository.save(any(Offer.class))).thenAnswer(call -> call.getArgument(0));

        OfferResDto created = offerServices.createOffer(request(List.of(" Tech ", "TECH", "Sale")));

        assertThat(created.tags()).containsExactly("sale", "tech");
        verify(tagRepository, times(1)).save(any(Tag.class));
    }

    @ParameterizedTest(name = "exists={0} -> {1}")
    @CsvSource({"false,ma.youcode.affiliatelink.shared.exception.ResourceNotFoundException",
            "true,ma.youcode.affiliatelink.shared.exception.ConflictException"})
    void createOffer_missingOrInactiveAdvertiser_isRejected(boolean exists, Class<? extends RuntimeException> expected) {
        when(advertiserApi.existsById(7L)).thenReturn(exists);
        lenient().when(advertiserApi.isActive(7L)).thenReturn(false);

        assertThatThrownBy(() -> offerServices.createOffer(request(List.of()))).isInstanceOf(expected);

        verify(offerRepository, never()).save(any());
    }
}
