package ma.youcode.affiliatelink.offer.controller;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import ma.youcode.affiliatelink.offer.dto.request.CampaignReqDto;
import ma.youcode.affiliatelink.offer.dto.response.CampaignResDto;
import ma.youcode.affiliatelink.offer.enums.CampaignStatus;
import ma.youcode.affiliatelink.offer.service.inter.CampaignService;
import ma.youcode.affiliatelink.security.CurrentUser;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
public class CampaignController {
    private final CampaignService services;

    @PostMapping("/offres/{offerId}/campaigns")
    @ResponseStatus(HttpStatus.CREATED)
    public CampaignResDto create(@PathVariable Long offerId,
                                 @AuthenticationPrincipal CurrentUser user,
                                 @Valid @RequestBody CampaignReqDto dto) {
        return services.create(offerId, user.profileId(), dto);
    }

    @GetMapping("/campaigns")
    public List<CampaignResDto> get(@RequestParam(defaultValue = "ACTIVE") CampaignStatus status) {
        return services.getByStatus(status);
    }

    @PatchMapping("/campaigns/{id}/status")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void changeStatus(@PathVariable Long id,
                             @AuthenticationPrincipal CurrentUser user,
                             @RequestParam CampaignStatus status) {
        services.changeStatus(id, user.profileId(), status);
    }
}