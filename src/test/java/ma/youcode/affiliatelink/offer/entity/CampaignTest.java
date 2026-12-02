package ma.youcode.affiliatelink.offer.entity;

import ma.youcode.affiliatelink.offer.enums.CampaignStatus;
import ma.youcode.affiliatelink.shared.exception.ConflictException;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.time.LocalDate;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class CampaignTest {

    private Campaign campaignIn(CampaignStatus status) {
        Campaign campaign = Campaign.builder()
                .name("Campaign")
                .startDate(LocalDate.now().minusDays(1))
                .endDate(LocalDate.now().plusDays(10))
                .build();
        if (status != CampaignStatus.DRAFT) {
            campaign.transitionTo(CampaignStatus.ACTIVE);
        }
        if (status == CampaignStatus.PAUSED || status == CampaignStatus.ENDED) {
            campaign.transitionTo(status);
        }
        return campaign;
    }

    @ParameterizedTest(name = "{0} -> {1}")
    @CsvSource({"DRAFT,ACTIVE", "ACTIVE,PAUSED", "ACTIVE,ENDED", "PAUSED,ACTIVE", "PAUSED,ENDED"})
    void transitionTo_allowedTransition_changesStatus(CampaignStatus from, CampaignStatus to) {
        Campaign campaign = campaignIn(from);

        campaign.transitionTo(to);

        assertThat(campaign.getStatus()).isEqualTo(to);
    }

    @ParameterizedTest(name = "{0} -> {1}")
    @CsvSource({"DRAFT,DRAFT", "DRAFT,PAUSED", "DRAFT,ENDED",
            "ACTIVE,DRAFT", "ACTIVE,ACTIVE",
            "PAUSED,DRAFT", "PAUSED,PAUSED",
            "ENDED,DRAFT", "ENDED,ACTIVE", "ENDED,PAUSED", "ENDED,ENDED"})
    void transitionTo_forbiddenTransition_throwsConflictAndKeepsStatus(CampaignStatus from, CampaignStatus to) {
        Campaign campaign = campaignIn(from);

        assertThatThrownBy(() -> campaign.transitionTo(to)).isInstanceOf(ConflictException.class);

        assertThat(campaign.getStatus()).isEqualTo(from);
    }
}
