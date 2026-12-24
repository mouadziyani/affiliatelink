package ma.youcode.affiliatelink.affiliate.repository;

import ma.youcode.affiliatelink.affiliate.entity.Click;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDateTime;
import java.util.UUID;

public interface ClickRepository extends JpaRepository<Click, UUID> {

    boolean existsByParticipationIdAndIpHashAndBillableTrueAndCreatedAtAfter(
            Long participationId, String ipHash, LocalDateTime since);
    long countByParticipationIdAndBillable(Long participationId, boolean billable);

    long countByCampaignIdAndBillable(Long campaignId, boolean billable);
}