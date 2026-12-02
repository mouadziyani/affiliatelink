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

import java.time.Duration;
import java.time.LocalDate;
import java.util.UUID;

import static org.awaitility.Awaitility.await;
import static org.hamcrest.Matchers.contains;
import static org.springframework.http.MediaType.APPLICATION_JSON;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class AdvertiserSuspensionIT {

    @ServiceConnection
    static PostgreSQLContainer postgres = new PostgreSQLContainer("postgres:17-alpine");

    @Autowired
    private MockMvc mvc;

    private ResultActions send(String url, String json) throws Exception {
        return mvc.perform(post(url).contentType(APPLICATION_JSON).content(json));
    }

    private int create(String url, String json) throws Exception {
        String response = send(url, json).andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        return JsonPath.read(response, "$.id");
    }

    private void changeStatus(int profileId, String status) throws Exception {
        mvc.perform(patch("/api/admin/profiles/{id}/status", profileId)
                        .contentType(APPLICATION_JSON).content("{\"statue\":\"" + status + "\"}"))
                .andExpect(status().isNoContent());
    }

    private int createActiveAdvertiser() throws Exception {
        String name = UUID.randomUUID().toString();
        int id = create("/api/advertisers", """
                {"email":"%s@example.com","companyName":"%s","sector":"tech","website":"https://example.com"}
                """.formatted(name, name));
        changeStatus(id, "ACTIVE");
        return id;
    }

    private String offerJson(int advertiserId) {
        return """
                {"advertiserId":%d,"title":"Offer","description":"Description","landingUrl":"https://example.com","offerNiche":"TECH"}
                """.formatted(advertiserId);
    }

    @Test
    void suspendingAdvertiser_pausesItsActiveCampaigns() throws Exception {
        int advertiserId = createActiveAdvertiser();
        int offerId = create("/api/offres", offerJson(advertiserId));
        int campaignId = create("/api/offres/" + offerId + "/campaigns", """
                {"name":"Campaign","startDate":"%s","endDate":"%s","budget":100,"payoutModel":"CPC","payoutValue":1}
                """.formatted(LocalDate.now(), LocalDate.now().plusDays(30)));
        mvc.perform(patch("/api/campaigns/{id}/status", campaignId).param("status", "ACTIVE"));

        changeStatus(advertiserId, "SUSPENDED");

        await().atMost(Duration.ofSeconds(10)).untilAsserted(() ->
                mvc.perform(get("/api/offres/{id}", offerId))
                        .andExpect(jsonPath("$.campaigns[0].status").value("PAUSED")));
    }

    @Test
    void suspendedAdvertiser_cannotCreateOffer() throws Exception {
        int advertiserId = createActiveAdvertiser();
        changeStatus(advertiserId, "SUSPENDED");

        send("/api/offres", offerJson(advertiserId))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.detail").value("Advertiser account must be active"));
    }
}
