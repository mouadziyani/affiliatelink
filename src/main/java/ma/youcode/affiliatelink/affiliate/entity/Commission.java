package ma.youcode.affiliatelink.affiliate.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import ma.youcode.affiliatelink.affiliate.enums.CommissionStatus;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;

@Entity
@Table(name = "affiliate_commissions")
@Getter
@Setter
@NoArgsConstructor
public class Commission {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "participation_id", nullable = false)
    private Long participationId;

    @Column(name = "campaign_id", nullable = false)
    private Long campaignId;

    @Column(name = "publisher_id", nullable = false)
    private Long publisherId;

    @Column(name = "advertiser_id", nullable = false)
    private Long advertiserId;

    @Column(name = "conversion_id")
    private Long conversionId;

    @Column(name = "click_id")
    private UUID clickId;

    @Column(nullable = false)
    private BigDecimal amount;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private CommissionStatus status = CommissionStatus.EN_ATTENTE;

    private String reason;

    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt = LocalDateTime.now();
}