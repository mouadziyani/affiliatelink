package ma.youcode.affiliatelink.affiliate.repository;

import ma.youcode.affiliatelink.affiliate.entity.Commission;
import ma.youcode.affiliatelink.affiliate.enums.CommissionStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.math.BigDecimal;

public interface CommissionRepository extends JpaRepository<Commission, Long> {

    @Query("select sum(c.amount) from Commission c " +
            "where c.participationId = :participationId and c.status = :status")
    BigDecimal sumByParticipation(@Param("participationId") Long participationId,
                                  @Param("status") CommissionStatus status);

    @Query("select sum(c.amount) from Commission c " +
            "where c.campaignId = :campaignId and c.status = :status")
    BigDecimal sumByCampaign(@Param("campaignId") Long campaignId,
                             @Param("status") CommissionStatus status);

    Page<Commission> findByPublisherId(Long publisherId, Pageable pageable);

    Page<Commission> findByAdvertiserId(Long advertiserId, Pageable pageable);
}