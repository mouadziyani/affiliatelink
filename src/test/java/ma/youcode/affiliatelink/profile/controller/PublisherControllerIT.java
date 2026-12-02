package ma.youcode.affiliatelink.profile.controller;

import ma.youcode.affiliatelink.profile.dto.response.PublisherResDto;
import ma.youcode.affiliatelink.profile.enums.ProfileStatue;
import ma.youcode.affiliatelink.profile.service.PublisherServices;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(PublisherController.class)
class PublisherControllerIT {

    @Autowired
    private MockMvc mvc;

    @MockitoBean
    private PublisherServices publisherServices;

    @Test
    void createPublisher_validRequest_returns201() throws Exception {
        when(publisherServices.createPub(any())).thenReturn(PublisherResDto.builder()
                .id(3L).email("pub@example.com").statue(ProfileStatue.PENDING).build());
        String body = """
                {"email":"pub@example.com","firstName":"Sara","lastName":"Ali","niche":"TECH","bio":"Tech blog","country":"MA"}
                """;

        mvc.perform(post("/api/publishers").contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.statue").value("PENDING"));
    }

    @Test
    void createPublisher_invalidRequest_returns400ProblemDetail() throws Exception {
        String body = """
                {"email":"not-an-email"}
                """;

        mvc.perform(post("/api/publishers").contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.detail").value("Request validation failed"))
                .andExpect(jsonPath("$.errors.email").exists());

        verifyNoInteractions(publisherServices);
    }
}
