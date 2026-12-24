package ma.youcode.affiliatelink.offer.entity;

import ma.youcode.affiliatelink.offer.enums.CampaignStatus;
import ma.youcode.affiliatelink.offer.enums.PayoutModel;
import ma.youcode.affiliatelink.shared.exception.ConflictException;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class CampaignTest {

    private Campaign campaign(LocalDate endDate) {
        return Campaign.builder().name("Sérum éclat").startDate(LocalDate.now().minusDays(5)).endDate(endDate)
                .budget(new BigDecimal("1000")).payoutModel(PayoutModel.CPC).payoutValue(new BigDecimal("2")).build();
    }

    @Test
    void newCampaign_isDraft() {
        assertThat(campaign(LocalDate.now().plusDays(10)).getStatus()).isEqualTo(CampaignStatus.DRAFT);
    }

    @Test
    void transitionTo_draftToActive_isAllowed() {
        Campaign campaign = campaign(LocalDate.now().plusDays(10));

        campaign.transitionTo(CampaignStatus.ACTIVE);

        assertThat(campaign.getStatus()).isEqualTo(CampaignStatus.ACTIVE);
    }

    @Test
    void transitionTo_activePausedEnded_isAllowed() {
        Campaign campaign = campaign(LocalDate.now().plusDays(10));
        campaign.transitionTo(CampaignStatus.ACTIVE);

        campaign.transitionTo(CampaignStatus.PAUSED);
        campaign.transitionTo(CampaignStatus.ENDED);

        assertThat(campaign.getStatus()).isEqualTo(CampaignStatus.ENDED);
    }

    @Test
    void transitionTo_draftToPaused_isRefused() {
        Campaign campaign = campaign(LocalDate.now().plusDays(10));

        assertThatThrownBy(() -> campaign.transitionTo(CampaignStatus.PAUSED)).isInstanceOf(ConflictException.class);
    }

    @Test
    void transitionTo_activateExpiredCampaign_isRefused() {
        Campaign campaign = campaign(LocalDate.now().minusDays(1));

        assertThatThrownBy(() -> campaign.transitionTo(CampaignStatus.ACTIVE)).isInstanceOf(ConflictException.class);
        assertThat(campaign.getStatus()).isEqualTo(CampaignStatus.DRAFT);
    }

    @Test
    void pauseForAdvertiserSuspension_pausesOnlyActiveCampaign() {
        Campaign active = campaign(LocalDate.now().plusDays(10));
        active.transitionTo(CampaignStatus.ACTIVE);
        Campaign draft = campaign(LocalDate.now().plusDays(10));

        active.pauseForAdvertiserSuspension();
        draft.pauseForAdvertiserSuspension();

        assertThat(active.getStatus()).isEqualTo(CampaignStatus.PAUSED);
        assertThat(draft.getStatus()).isEqualTo(CampaignStatus.DRAFT);
    }

    @Test
    void offer_addCampaign_linksBothSides() {
        Offer offer = Offer.builder().id(1L).build();
        Campaign campaign = campaign(LocalDate.now().plusDays(10));

        offer.addCampaign(campaign);

        assertThat(offer.getCampaigns()).containsExactly(campaign);
        assertThat(campaign.getOffer()).isSameAs(offer);
    }
}
