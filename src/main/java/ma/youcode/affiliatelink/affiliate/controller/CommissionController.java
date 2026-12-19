package ma.youcode.affiliatelink.affiliate.controller;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import ma.youcode.affiliatelink.affiliate.dto.request.DecisionReqDto;
import ma.youcode.affiliatelink.affiliate.dto.response.CommissionResDto;
import ma.youcode.affiliatelink.affiliate.service.inter.CommissionService;
import ma.youcode.affiliatelink.affiliate.service.inter.DashboardService;
import ma.youcode.affiliatelink.security.CurrentUser;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/commissions")
@RequiredArgsConstructor
public class CommissionController {

    private final CommissionService commissionService;
    private final DashboardService dashboardService;

    // US5 : {"validate": true}  ou  {"validate": false, "reason": "commande annulée"}
    @PatchMapping("/{id}")
    public CommissionResDto decide(@PathVariable Long id,
                                   @AuthenticationPrincipal CurrentUser user,
                                   @Valid @RequestBody DecisionReqDto request) {
        return commissionService.decide(user.profileId(), id, request);
    }

    // US6 : mes commissions (publisher) ou celles de mes campagnes (advertiser)
    @GetMapping
    public Page<CommissionResDto> myCommissions(@AuthenticationPrincipal CurrentUser user,
                                                @RequestParam(defaultValue = "0") int page,
                                                @RequestParam(defaultValue = "10") int size) {
        return dashboardService.commissions(user, PageRequest.of(page, size));
    }
}