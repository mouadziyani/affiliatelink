package ma.youcode.affiliatelink.affiliate.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;

@Entity
@Table(name = "affiliate_budgets")
@Getter
@Setter
@NoArgsConstructor
public class CampaignBudget {

    @Id
    @Column(name = "campaign_id")
    private Long campaignId;

    @Column(nullable = false)
    private BigDecimal total;

    @Column(nullable = false)
    private BigDecimal engaged = BigDecimal.ZERO;

    public BigDecimal getRemaining() {
        return total.subtract(engaged);
    }
}