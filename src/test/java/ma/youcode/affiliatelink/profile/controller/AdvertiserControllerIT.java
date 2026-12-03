package ma.youcode.affiliatelink.profile.controller;

import ma.youcode.affiliatelink.profile.dto.response.AdvertiserResDto;
import ma.youcode.affiliatelink.profile.enums.ProfileStatue;
import ma.youcode.affiliatelink.profile.service.AdvertiserServices;
import ma.youcode.affiliatelink.shared.exception.ConflictException;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(AdvertiserController.class)
class AdvertiserControllerIT {

    private static final String BODY = """
            {"email":"ad@example.com","companyName":"Acme","sector":"tech","website":"https://acme.com"}
            """;

    @Autowired
    private MockMvc mvc;

    @MockitoBean
    private AdvertiserServices advertiserServices;

    @Test
    void createAdvertiser_validRequest_returns201() throws Exception {
        when(advertiserServices.createAdvertiser(any())).thenReturn(AdvertiserResDto.builder()
                .id(1L).email("ad@example.com").statue(ProfileStatue.PENDING).build());

        mvc.perform(post("/api/advertisers").contentType(MediaType.APPLICATION_JSON).content(BODY))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.statue").value("PENDING"));
    }

    @Test
    void createAdvertiser_duplicateEmail_returns409ProblemDetail() throws Exception {
        when(advertiserServices.createAdvertiser(any())).thenThrow(new ConflictException("Email is already in use"));

        mvc.perform(post("/api/advertisers").contentType(MediaType.APPLICATION_JSON).content(BODY))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409))
                .andExpect(jsonPath("$.title").value("Conflict"))
                .andExpect(jsonPath("$.detail").value("Email is already in use"))
                .andExpect(jsonPath("$.instance").value("/api/advertisers"));
    }
}
