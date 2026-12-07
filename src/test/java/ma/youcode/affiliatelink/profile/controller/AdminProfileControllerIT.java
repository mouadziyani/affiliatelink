package ma.youcode.affiliatelink.profile.controller;

import ma.youcode.affiliatelink.profile.dto.request.ProfileReqDto;
import ma.youcode.affiliatelink.profile.enums.ProfileStatue;
import ma.youcode.affiliatelink.profile.service.ProfileServices;
import ma.youcode.affiliatelink.shared.exception.ResourceNotFoundException;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(AdminProfileController.class)
class AdminProfileControllerIT {

    private static final String SUSPEND = """
            {"statue":"SUSPENDED"}
            """;

    @Autowired
    private MockMvc mvc;

    @MockitoBean
    private ProfileServices profileServices;

    @Test
    void updateStatus_existingProfile_returns204() throws Exception {
        mvc.perform(patch("/api/admin/profiles/1/status").contentType(MediaType.APPLICATION_JSON).content(SUSPEND))
                .andExpect(status().isNoContent());

        verify(profileServices).update(1L, new ProfileReqDto(ProfileStatue.SUSPENDED));
    }

    @Test
    void updateStatus_unknownProfile_returns404ProblemDetail() throws Exception {
        when(profileServices.update(eq(99L), any())).thenThrow(new ResourceNotFoundException("Profile not found"));

        mvc.perform(patch("/api/admin/profiles/99/status").contentType(MediaType.APPLICATION_JSON).content(SUSPEND))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.title").value("Not Found"))
                .andExpect(jsonPath("$.detail").value("Profile not found"));
    }
}
