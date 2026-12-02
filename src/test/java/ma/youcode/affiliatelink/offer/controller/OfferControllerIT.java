package ma.youcode.affiliatelink.offer.controller;

import ma.youcode.affiliatelink.offer.dto.response.OfferResDto;
import ma.youcode.affiliatelink.offer.enums.OfferNiche;
import ma.youcode.affiliatelink.offer.service.OfferServices;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(OfferController.class)
class OfferControllerIT {

    @Autowired
    private MockMvc mvc;

    @MockitoBean
    private OfferServices offerServices;

    @Test
    void createOffer_validRequest_returns201() throws Exception {
        when(offerServices.createOffer(any())).thenReturn(new OfferResDto(1L, 2L, "Laptop", "Description",
                "https://example.com", OfferNiche.TECH, null, List.of("tech"), List.of()));
        String body = """
                {"advertiserId":2,"title":"Laptop","description":"Description","landingUrl":"https://example.com","offerNiche":"TECH","tags":["Tech"]}
                """;

        mvc.perform(post("/api/offres").contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.title").value("Laptop"))
                .andExpect(jsonPath("$.tags[0]").value("tech"));
    }

    @Test
    void createOffer_invalidRequest_returns400ProblemDetail() throws Exception {
        String body = """
                {"advertiserId":2,"title":"","description":"Description","landingUrl":"https://example.com","offerNiche":"TECH"}
                """;

        mvc.perform(post("/api/offres").contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.detail").value("Request validation failed"))
                .andExpect(jsonPath("$.errors.title").exists());

        verifyNoInteractions(offerServices);
    }
}
