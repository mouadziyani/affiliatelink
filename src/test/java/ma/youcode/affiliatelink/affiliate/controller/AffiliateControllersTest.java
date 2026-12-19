package ma.youcode.affiliatelink.affiliate.controller;

import ma.youcode.affiliatelink.affiliate.dto.request.DecisionReqDto;
import ma.youcode.affiliatelink.affiliate.dto.request.PostbackReqDto;
import ma.youcode.affiliatelink.affiliate.dto.response.CommissionResDto;
import ma.youcode.affiliatelink.affiliate.dto.response.ConversionResDto;
import ma.youcode.affiliatelink.affiliate.dto.response.ParticipationResDto;
import ma.youcode.affiliatelink.affiliate.dto.response.PostbackResult;
import ma.youcode.affiliatelink.affiliate.enums.CommissionStatus;
import ma.youcode.affiliatelink.affiliate.enums.ConversionType;
import ma.youcode.affiliatelink.affiliate.service.PostbackRateLimiter;
import ma.youcode.affiliatelink.affiliate.service.inter.CommissionService;
import ma.youcode.affiliatelink.affiliate.service.inter.ConversionService;
import ma.youcode.affiliatelink.affiliate.service.inter.DashboardService;
import ma.youcode.affiliatelink.affiliate.service.inter.ParticipationService;
import ma.youcode.affiliatelink.affiliate.service.inter.TrackingService;
import ma.youcode.affiliatelink.security.CurrentUser;
import ma.youcode.affiliatelink.shared.exception.TooManyRequestsException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.mock.web.MockHttpServletRequest;

import java.math.BigDecimal;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AffiliateControllersTest {

    private final CurrentUser salma = new CurrentUser(1L, 10L, "ADVERTISER");
    private final CurrentUser youssef = new CurrentUser(3L, 30L, "PUBLISHER");

    @Mock
    private ConversionService conversionService;
    @Mock
    private PostbackRateLimiter rateLimiter;
    @Mock
    private TrackingService trackingService;
    @Mock
    private ParticipationService participationService;
    @Mock
    private CommissionService commissionService;
    @Mock
    private DashboardService dashboardService;

    private final PostbackReqDto postback = new PostbackReqDto(UUID.randomUUID(), "CMD-1", ConversionType.SALE, null);
    private final ConversionResDto conversion = new ConversionResDto(5L, postback.clickId(), 3L, "CMD-1", ConversionType.SALE);

    @Test
    void postback_newConversion_returns201() {
        when(conversionService.declare(10L, postback)).thenReturn(new PostbackResult(conversion, true));

        ResponseEntity<ConversionResDto> response = new PostbackController(conversionService, rateLimiter).declare(salma, postback);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        verify(rateLimiter).check(10L);
    }

    @Test
    void postback_alreadyReceived_returns200() {
        when(conversionService.declare(10L, postback)).thenReturn(new PostbackResult(conversion, false));

        assertThat(new PostbackController(conversionService, rateLimiter).declare(salma, postback).getStatusCode())
                .isEqualTo(HttpStatus.OK);
    }

    @Test
    void postback_overRateLimit_isRefusedBeforeProcessing() {
        doThrow(new TooManyRequestsException("Too many postbacks", 30)).when(rateLimiter).check(10L);
        PostbackController controller = new PostbackController(conversionService, rateLimiter);

        assertThatThrownBy(() -> controller.declare(salma, postback)).isInstanceOf(TooManyRequestsException.class);
        verifyNoInteractions(conversionService);
    }

    @Test
    void redirect_returns302WithLocation() {
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.setRemoteAddr("1.2.3.4");
        when(trackingService.click("code-123", "1.2.3.4")).thenReturn("https://shop.ma?aff_click_id=1");

        ResponseEntity<Void> response = new RedirectController(trackingService).redirect("code-123", request);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.FOUND);
        assertThat(response.getHeaders().getFirst("Location")).isEqualTo("https://shop.ma?aff_click_id=1");
    }

    @Test
    void join_usesPublisherIdFromToken() {
        when(participationService.join(30L, 3L)).thenReturn(new ParticipationResDto(7L, 30L, 3L, "link"));

        assertThat(new ParticipationController(participationService).join(3L, youssef).id()).isEqualTo(7L);
    }

    @Test
    void decide_usesAdvertiserIdFromToken() {
        DecisionReqDto decision = new DecisionReqDto(true, null);
        when(commissionService.decide(10L, 1L, decision))
                .thenReturn(new CommissionResDto(1L, 3L, 30L, BigDecimal.TEN, CommissionStatus.VALIDEE, null));

        assertThat(new CommissionController(commissionService, dashboardService).decide(1L, salma, decision).status())
                .isEqualTo(CommissionStatus.VALIDEE);
    }

    @Test
    void dashboard_endpoints_delegateWithProfileFromToken() {
        when(dashboardService.publisherStats(30L, PageRequest.of(0, 10))).thenReturn(Page.empty());
        when(dashboardService.advertiserStats(10L, PageRequest.of(0, 10))).thenReturn(Page.empty());
        when(dashboardService.commissions(youssef, PageRequest.of(0, 10))).thenReturn(Page.empty());
        DashboardController dashboard = new DashboardController(dashboardService);

        assertThat(dashboard.publisherStats(youssef, 0, 10)).isEmpty();
        assertThat(dashboard.advertiserStats(salma, 0, 10)).isEmpty();
        assertThat(new CommissionController(commissionService, dashboardService).myCommissions(youssef, 0, 10)).isEmpty();
        dashboard.campaignStats(salma, 3L);
        verify(dashboardService).campaignStats(10L, 3L);
    }
}
