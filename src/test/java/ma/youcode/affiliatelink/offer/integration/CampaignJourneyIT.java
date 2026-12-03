package ma.youcode.affiliatelink.offer.integration;

import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.testcontainers.postgresql.PostgreSQLContainer;

import java.time.LocalDate;
import java.util.UUID;

import static org.hamcrest.Matchers.contains;
import static org.springframework.http.MediaType.APPLICATION_JSON;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class CampaignJourneyIT {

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

    private int createOfferOfActiveAdvertiser() throws Exception {
        String name = UUID.randomUUID().toString();
        int advertiserId = create("/api/advertisers", """
                {"email":"%s@example.com","companyName":"%s","sector":"tech","website":"https://example.com"}
                """.formatted(name, name));
        mvc.perform(patch("/api/admin/profiles/{id}/status", advertiserId)
                .contentType(APPLICATION_JSON).content("{\"statue\":\"ACTIVE\"}"));
        return create("/api/offres", """
                {"advertiserId":%d,"title":"Offer","description":"Description","landingUrl":"https://example.com","offerNiche":"TECH"}
                """.formatted(advertiserId));
    }

    private int createCampaign(int offerId, LocalDate start, LocalDate end) throws Exception {
        return create("/api/offres/" + offerId + "/campaigns", """
                {"name":"Campaign","startDate":"%s","endDate":"%s","budget":100,"payoutModel":"CPC","payoutValue":1}
                """.formatted(start, end));
    }

    private ResultActions activate(int campaignId) throws Exception {
        return mvc.perform(patch("/api/campaigns/{id}/status", campaignId).param("status", "ACTIVE"));
    }

    @Test
    void activatingSecondCampaign_pausesFirstOne() throws Exception {
        int offerId = createOfferOfActiveAdvertiser();
        int first = createCampaign(offerId, LocalDate.now(), LocalDate.now().plusDays(30));
        int second = createCampaign(offerId, LocalDate.now(), LocalDate.now().plusDays(30));

        activate(first).andExpect(status().isNoContent());
        activate(second).andExpect(status().isNoContent());

        mvc.perform(get("/api/offres/{id}", offerId))
                .andExpect(jsonPath("$.campaigns[?(@.id == " + first + ")].status", contains("PAUSED")))
                .andExpect(jsonPath("$.campaigns[?(@.id == " + second + ")].status", contains("ACTIVE")));
    }

    @Test
    void activatingExpiredCampaign_returns409() throws Exception {
        int offerId = createOfferOfActiveAdvertiser();
        int expired = createCampaign(offerId, LocalDate.now().minusDays(10), LocalDate.now().minusDays(1));

        activate(expired)
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.detail").value("Expired campaign cannot be activated"));
    }
}
