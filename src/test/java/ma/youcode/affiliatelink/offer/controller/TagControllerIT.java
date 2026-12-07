package ma.youcode.affiliatelink.offer.controller;

import ma.youcode.affiliatelink.offer.dto.response.TagResDto;
import ma.youcode.affiliatelink.offer.service.TagServices;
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

@WebMvcTest(TagController.class)
class TagControllerIT {

    @Autowired
    private MockMvc mvc;

    @MockitoBean
    private TagServices tagServices;

    @Test
    void createTag_validRequest_returns201() throws Exception {
        when(tagServices.create(any())).thenReturn(new TagResDto(1L, "tech"));

        mvc.perform(post("/api/tags").contentType(MediaType.APPLICATION_JSON).content("{\"name\":\"Tech\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.name").value("tech"));
    }

    @Test
    void createTag_blankName_returns400ProblemDetail() throws Exception {
        mvc.perform(post("/api/tags").contentType(MediaType.APPLICATION_JSON).content("{\"name\":\" \"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detail").value("Request validation failed"))
                .andExpect(jsonPath("$.errors.name").exists());

        verifyNoInteractions(tagServices);
    }
}
