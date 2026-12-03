package ma.youcode.affiliatelink.offer.controller;

import ma.youcode.affiliatelink.offer.dto.response.CampaignResDto;
import ma.youcode.affiliatelink.offer.enums.CampaignStatus;
import ma.youcode.affiliatelink.offer.enums.PayoutModel;
import ma.youcode.affiliatelink.offer.service.CampaignServices;
import ma.youcode.affiliatelink.shared.exception.ConflictException;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.time.LocalDate;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(CampaignController.class)
class CampaignControllerIT {

    @Autowired
    private MockMvc mvc;

    @MockitoBean
    private CampaignServices campaignServices;

    @Test
    void createCampaign_validRequest_returns201() throws Exception {
        LocalDate start = LocalDate.now();
        when(campaignServices.create(eq(4L), any())).thenReturn(new CampaignResDto(1L, 4L, "Launch", start,
                start.plusDays(10), BigDecimal.TEN, PayoutModel.CPC, BigDecimal.ONE, CampaignStatus.DRAFT));
        String body = """
                {"name":"Launch","startDate":"%s","endDate":"%s","budget":10,"payoutModel":"CPC","payoutValue":1}
                """.formatted(start, start.plusDays(10));

        mvc.perform(post("/api/offres/4/campaigns").contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("DRAFT"));
    }

    @Test
    void changeStatus_forbiddenTransition_returns409ProblemDetail() throws Exception {
        doThrow(new ConflictException("Campaign transition from DRAFT to ENDED is not allowed"))
                .when(campaignServices).changeStatus(1L, CampaignStatus.ENDED);

        mvc.perform(patch("/api/campaigns/1/status").param("status", "ENDED"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409))
                .andExpect(jsonPath("$.detail").value("Campaign transition from DRAFT to ENDED is not allowed"))
                .andExpect(jsonPath("$.instance").value("/api/campaigns/1/status"));
    }
}
