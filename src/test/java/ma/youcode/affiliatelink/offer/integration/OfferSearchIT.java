package ma.youcode.affiliatelink.offer.integration;

import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.web.servlet.MockMvc;
import org.testcontainers.postgresql.PostgreSQLContainer;

import static org.hamcrest.Matchers.contains;
import static org.springframework.http.MediaType.APPLICATION_JSON;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class OfferSearchIT {

    @ServiceConnection
    static PostgreSQLContainer postgres = new PostgreSQLContainer("postgres:17-alpine");

    @Autowired
    private MockMvc mvc;

    private int create(String url, String json) throws Exception {
        String response = mvc.perform(post(url).contentType(APPLICATION_JSON).content(json))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        return JsonPath.read(response, "$.id");
    }

    @Test
    void search_returnsRequestedPageSortedByTitle() throws Exception {
        int advertiserId = create("/api/advertisers", """
                {"email":"search@example.com","companyName":"Search Co","sector":"tech","website":"https://example.com"}
                """);
        mvc.perform(patch("/api/admin/profiles/{id}/status", advertiserId)
                .contentType(APPLICATION_JSON).content("{\"statue\":\"ACTIVE\"}"));
        for (String title : new String[]{"Charlie", "Alpha", "Bravo"}) {
            create("/api/offres", """
                    {"advertiserId":%d,"title":"%s","description":"Description","landingUrl":"https://example.com","offerNiche":"TECH"}
                    """.formatted(advertiserId, title));
        }

        mvc.perform(get("/api/offres")
                        .param("advertiserId", String.valueOf(advertiserId))
                        .param("page", "0")
                        .param("size", "2")
                        .param("sort", "title,asc"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[*].title", contains("Alpha", "Bravo")))
                .andExpect(jsonPath("$.totalElements").value(3))
                .andExpect(jsonPath("$.totalPages").value(2));
    }

    @Test
    void search_invalidPageSize_returns400() throws Exception {
        mvc.perform(get("/api/offres").param("size", "0"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detail").value("Invalid page or size"));
    }
}
