package ma.youcode.affiliatelink.affiliate.service.impl;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import ma.youcode.affiliatelink.affiliate.dto.request.DecisionReqDto;
import ma.youcode.affiliatelink.affiliate.dto.response.CommissionResDto;
import ma.youcode.affiliatelink.affiliate.entity.Commission;
import ma.youcode.affiliatelink.affiliate.entity.Participation;
import ma.youcode.affiliatelink.affiliate.enums.CommissionStatus;
import ma.youcode.affiliatelink.affiliate.mapper.AffiliateMapper;
import ma.youcode.affiliatelink.affiliate.repository.CommissionRepository;
import ma.youcode.affiliatelink.affiliate.service.inter.BudgetService;
import ma.youcode.affiliatelink.affiliate.service.inter.CommissionService;
import ma.youcode.affiliatelink.offer.CampaignInfo;
import ma.youcode.affiliatelink.shared.exception.ConflictException;
import ma.youcode.affiliatelink.shared.exception.ResourceNotFoundException;
import ma.youcode.affiliatelink.shared.metrics.AffiliateMetrics;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class CommissionServiceImp implements CommissionService {

    private final CommissionRepository commissionRepository;
    private final BudgetService budgetService;
    private final AffiliateMapper mapper;
    private final AffiliateMetrics metrics;

    // US4 : crée une commission EN_ATTENTE. Renvoie false si le budget est épuisé.
    @Override
    @Transactional
    public boolean create(CampaignInfo campaign, Participation participation, BigDecimal amount,
                          Long conversionId, UUID clickId) {
        if (!budgetService.reserve(campaign, amount)) {
            return false;
        }
        Commission commission = new Commission();
        commission.setParticipationId(participation.getId());
        commission.setCampaignId(campaign.id());
        commission.setPublisherId(participation.getPublisherId());
        commission.setAdvertiserId(campaign.advertiserId());
        commission.setConversionId(conversionId);
        commission.setClickId(clickId);
        commission.setAmount(amount);
        commissionRepository.save(commission);

        // métrique affiliate.commissions, tag modele : CPC, CPL ou CPA
        metrics.commission(campaign.payoutModel());
        log.info("Commission created on campaign {} for participation {}", campaign.id(), participation.getId());
        return true;
    }

    // US5 : l'advertiser valide ou refuse une commission
    @Override
    @Transactional
    public CommissionResDto decide(Long advertiserId, Long commissionId, DecisionReqDto request) {

        // 1. la commission doit exister (404)
        Commission commission = commissionRepository.findById(commissionId)
                .orElseThrow(() -> new ResourceNotFoundException("Commission not found"));

        // 2. seul l'advertiser de la campagne décide (Karim -> 403)
        if (!commission.getAdvertiserId().equals(advertiserId)) {
            log.warn("Advertiser {} tried to decide on commission {} of another campaign", advertiserId, commissionId);
            throw new AccessDeniedException("Not your campaign");
        }

        // 3. une commission déjà validée ou refusée ne change plus (409)
        if (commission.getStatus() != CommissionStatus.EN_ATTENTE) {
            log.warn("Commission {} already {}", commissionId, commission.getStatus());
            throw new ConflictException("Commission already " + commission.getStatus());
        }

        if (request.validate()) {
            // 4. validation
            commission.setStatus(CommissionStatus.VALIDEE);
            metrics.commissionDecision("validee");
        } else {
            // 5. refus : motif obligatoire, et l'argent revient au budget
            if (request.reason() == null || request.reason().isBlank()) {
                throw new ConflictException("A reason is required to refuse");
            }
            commission.setStatus(CommissionStatus.REFUSEE);
            commission.setReason(request.reason());
            budgetService.release(commission.getCampaignId(), commission.getAmount());
            metrics.commissionDecision("refusee");
        }
        log.info("Commission {} is now {}", commissionId, commission.getStatus());
        return mapper.toDto(commission);
    }
}