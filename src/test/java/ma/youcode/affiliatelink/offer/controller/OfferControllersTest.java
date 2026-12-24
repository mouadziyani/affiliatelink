package ma.youcode.affiliatelink.offer.controller;

import ma.youcode.affiliatelink.offer.dto.request.OfferReqDto;
import ma.youcode.affiliatelink.offer.dto.request.TagReqDto;
import ma.youcode.affiliatelink.offer.dto.response.OfferResDto;
import ma.youcode.affiliatelink.offer.dto.response.TagResDto;
import ma.youcode.affiliatelink.offer.enums.CampaignStatus;
import ma.youcode.affiliatelink.offer.enums.OfferNiche;
import ma.youcode.affiliatelink.offer.service.inter.CampaignService;
import ma.youcode.affiliatelink.offer.service.inter.OfferService;
import ma.youcode.affiliatelink.offer.service.inter.TagService;
import ma.youcode.affiliatelink.security.CurrentUser;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class OfferControllersTest {

    private final CurrentUser salma = new CurrentUser(1L, 10L, "ADVERTISER");

    @Mock
    private OfferService offerService;
    @Mock
    private CampaignService campaignService;
    @Mock
    private TagService tagService;

    private OfferResDto offerDto() {
        return new OfferResDto(1L, 10L, "Sérum", "d", "https://shop.ma", OfferNiche.BEAUTY, null, List.of(), List.of());
    }

    @Test
    void search_validParams_delegatesToService() {
        when(offerService.search(eq(OfferNiche.BEAUTY), isNull(), isNull(), isNull(), any(Pageable.class)))
                .thenReturn(new PageImpl<>(List.of(offerDto())));

        assertThat(new OfferController(offerService)
                .search(OfferNiche.BEAUTY, null, null, null, 0, 10, "title,asc").getContent()).hasSize(1);
    }

    @Test
    void search_sizeTooBig_returns400() {
        OfferController controller = new OfferController(offerService);

        assertThatThrownBy(() -> controller.search(null, null, null, null, 0, 500, "createdAt,desc"))
                .isInstanceOf(ResponseStatusException.class);
        verifyNoInteractions(offerService);
    }

    @Test
    void search_unknownSortProperty_returns400() {
        OfferController controller = new OfferController(offerService);

        assertThatThrownBy(() -> controller.search(null, null, null, null, 0, 10, "password,asc"))
                .isInstanceOf(ResponseStatusException.class);
    }

    @Test
    void search_badSortDirection_returns400() {
        OfferController controller = new OfferController(offerService);

        assertThatThrownBy(() -> controller.search(null, null, null, null, 0, 10, "title,up"))
                .isInstanceOf(ResponseStatusException.class);
    }

    @Test
    void createOffer_usesAdvertiserIdFromToken_returns201() {
        OfferReqDto request = new OfferReqDto("Sérum", "d", "https://shop.ma", OfferNiche.BEAUTY, List.of());
        when(offerService.createOffer(10L, request)).thenReturn(offerDto());
        OfferController controller = new OfferController(offerService);

        assertThat(controller.createOffer(salma, request).getStatusCode()).isEqualTo(HttpStatus.CREATED);
    }

    @Test
    void getAndUpdateOffer_return200() {
        OfferReqDto request = new OfferReqDto("Sérum", "d", "https://shop.ma", OfferNiche.BEAUTY, List.of());
        when(offerService.getOfferById(1L)).thenReturn(offerDto());
        when(offerService.updateOffer(1L, 10L, request)).thenReturn(offerDto());
        OfferController controller = new OfferController(offerService);

        assertThat(controller.getOfferById(1L).getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(controller.updateOffer(1L, salma, request).getStatusCode()).isEqualTo(HttpStatus.OK);
    }

    @Test
    void campaignController_delegatesWithAdvertiserFromToken() {
        CampaignController controller = new CampaignController(campaignService);
        when(campaignService.getByStatus(CampaignStatus.ACTIVE)).thenReturn(List.of());

        controller.changeStatus(5L, salma, CampaignStatus.PAUSED);

        verify(campaignService).changeStatus(5L, 10L, CampaignStatus.PAUSED);
        assertThat(controller.get(CampaignStatus.ACTIVE)).isEmpty();
    }

    @Test
    void tagController_createAndList() {
        TagController controller = new TagController(tagService);
        when(tagService.create(new TagReqDto("beauty"))).thenReturn(new TagResDto(1L, "beauty"));
        when(tagService.getAll()).thenReturn(List.of(new TagResDto(1L, "beauty")));

        assertThat(controller.create(new TagReqDto("beauty")).name()).isEqualTo("beauty");
        assertThat(controller.getAll()).hasSize(1);
    }
}
