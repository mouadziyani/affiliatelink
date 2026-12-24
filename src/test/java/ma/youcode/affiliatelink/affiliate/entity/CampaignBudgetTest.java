package ma.youcode.affiliatelink.affiliate.entity;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;

class CampaignBudgetTest {

    @Test
    void getRemaining_isTotalMinusEngaged() {
        CampaignBudget budget = new CampaignBudget();
        budget.setTotal(new BigDecimal("1000"));
        budget.setEngaged(new BigDecimal("400"));

        assertThat(budget.getRemaining()).isEqualByComparingTo("600");
    }

    @Test
    void newBudget_nothingEngaged() {
        CampaignBudget budget = new CampaignBudget();
        budget.setTotal(new BigDecimal("1000"));

        assertThat(budget.getRemaining()).isEqualByComparingTo("1000");
    }
}
