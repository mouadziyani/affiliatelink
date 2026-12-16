package ma.youcode.affiliatelink.affiliate.controller;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import ma.youcode.affiliatelink.affiliate.dto.request.DecisionReqDto;
import ma.youcode.affiliatelink.affiliate.dto.response.CommissionResDto;
import ma.youcode.affiliatelink.affiliate.service.CommissionService;
import ma.youcode.affiliatelink.security.CurrentUser;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/commissions")
@RequiredArgsConstructor
public class CommissionController {

    private final CommissionService commissionService;

    @PatchMapping("/{id}")
    public CommissionResDto decide(@PathVariable Long id,
                                   @AuthenticationPrincipal CurrentUser user,
                                   @Valid @RequestBody DecisionReqDto request) {
        return commissionService.decide(user.profileId(), id, request);
    }
}