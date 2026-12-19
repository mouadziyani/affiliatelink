package ma.youcode.affiliatelink.affiliate.controller;

import lombok.RequiredArgsConstructor;
import ma.youcode.affiliatelink.affiliate.dto.response.ParticipationResDto;
import ma.youcode.affiliatelink.affiliate.service.inter.ParticipationService;
import ma.youcode.affiliatelink.security.CurrentUser;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/campaigns")
@RequiredArgsConstructor

public class ParticipationController {

    private final ParticipationService participationService;

    @PostMapping("/{campaignId}/participations")
    @ResponseStatus(HttpStatus.CREATED)
    public ParticipationResDto join(@PathVariable Long campaignId,
                                      @AuthenticationPrincipal CurrentUser user) {
        return participationService.join(user.profileId(), campaignId);
    }
}
