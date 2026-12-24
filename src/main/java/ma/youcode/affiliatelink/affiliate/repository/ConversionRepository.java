package ma.youcode.affiliatelink.affiliate.repository;

import ma.youcode.affiliatelink.affiliate.entity.Conversion;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface ConversionRepository extends JpaRepository<Conversion, Long> {

    Optional<Conversion> findByAdvertiserIdAndOrderId(Long advertiserId, String orderId);
    long countByParticipationId(Long participationId);

    long countByCampaignId(Long campaignId);
}