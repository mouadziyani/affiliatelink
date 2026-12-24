package ma.youcode.affiliatelink.affiliate.repository;

import ma.youcode.affiliatelink.affiliate.entity.Participation;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface ParticipationRepository extends JpaRepository<Participation, Long> {

    boolean existsByPublisherIdAndCampaignId(Long publisherId, Long campaignId);

    Optional<Participation> findByCode(String code);

    Page<Participation> findByPublisherId(Long publisherId, Pageable pageable);

    // US8 : active ou désactive tous les liens d'une campagne
    @Modifying
    @Query("update Participation p set p.active = :active where p.campaignId = :campaignId")
    int updateActiveByCampaignId(@Param("campaignId") Long campaignId, @Param("active") boolean active);
}