package ma.youcode.affiliatelink.profile.integration;

import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.testcontainers.postgresql.PostgreSQLContainer;

import static org.hamcrest.Matchers.hasSize;
import static org.springframework.http.MediaType.APPLICATION_JSON;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class AdvertiserRegistrationIT {

    @ServiceConnection
    static PostgreSQLContainer postgres = new PostgreSQLContainer("postgres:17-alpine");

    @Autowired
    private MockMvc mvc;

    private ResultActions register(String email, String company) throws Exception {
        String json = """
                {"email":"%s","companyName":"%s","sector":"tech","website":"https://example.com"}
                """.formatted(email, company);
        return mvc.perform(post("/api/advertisers").contentType(APPLICATION_JSON).content(json));
    }

    @Test
    void registeredAdvertiser_canBeConsultedWithPendingStatus() throws Exception {
        String response = register("new@example.com", "New Co")
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        int id = JsonPath.read(response, "$.id");

        mvc.perform(get("/api/advertisers/{id}", id))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.email").value("new@example.com"))
                .andExpect(jsonPath("$.statue").value("PENDING"));
    }

    @Test
    void registeringSameEmailTwice_returns409AndCreatesNoSecondProfile() throws Exception {
        register("dup@example.com", "Dup Co").andExpect(status().isCreated());

        register("dup@example.com", "Other Co")
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.detail").value("Email is already in use"));

        mvc.perform(get("/api/advertisers"))
                .andExpect(jsonPath("$[?(@.email == 'dup@example.com')]", hasSize(1)));
    }
}
