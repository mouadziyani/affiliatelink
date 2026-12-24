package ma.youcode.affiliatelink.shared.metrics;

import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class AffiliateMetricsTest {

    private SimpleMeterRegistry registry;
    private AffiliateMetrics metrics;

    @BeforeEach
    void setUp() {
        registry = new SimpleMeterRegistry();
        metrics = new AffiliateMetrics(registry);
    }

    @Test
    void click_countsBillableAndNonBillableSeparately() {
        metrics.click(true);
        metrics.click(true);
        metrics.click(false);

        assertThat(registry.counter("affiliate.clics", "facturable", "true").count()).isEqualTo(2);
        assertThat(registry.counter("affiliate.clics", "facturable", "false").count()).isEqualTo(1);
    }

    @Test
    void postback_recordsDurationWithResultAndReason() {
        metrics.postback(metrics.startPostback(), "refuse", "CLIC_INCONNU");

        assertThat(registry.timer("affiliate.postbacks", "resultat", "refuse", "raison", "CLIC_INCONNU")
                .count()).isEqualTo(1);
        assertThat(registry.timer("affiliate.postbacks", "resultat", "accepte", "raison", "AUCUNE")
                .count()).isZero();
    }

    @Test
    void commission_groupsCpaModels() {
        metrics.commission("CPA_FIXED");
        metrics.commission("CPA_PERCENT");
        metrics.commission("CPL");

        assertThat(registry.counter("affiliate.commissions", "modele", "CPA").count()).isEqualTo(2);
        assertThat(registry.counter("affiliate.commissions", "modele", "CPL").count()).isEqualTo(1);
    }

    @Test
    void campaignsPaused_addsTheNumberOfCampaigns() {
        metrics.campaignsPaused("advertiser_suspendu", 3);

        assertThat(registry.counter("affiliate.campagnes.pauses", "cause", "advertiser_suspendu")
                .count()).isEqualTo(3);
    }
}