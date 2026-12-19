package ma.youcode.affiliatelink.affiliate.controller;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import ma.youcode.affiliatelink.affiliate.dto.request.PostbackReqDto;
import ma.youcode.affiliatelink.affiliate.dto.response.ConversionResDto;
import ma.youcode.affiliatelink.affiliate.dto.response.PostbackResult;
import ma.youcode.affiliatelink.affiliate.service.PostbackRateLimiter;
import ma.youcode.affiliatelink.affiliate.service.inter.ConversionService;
import ma.youcode.affiliatelink.security.CurrentUser;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/postbacks")
@RequiredArgsConstructor
public class PostbackController {

    private final ConversionService conversionService;
    private final PostbackRateLimiter rateLimiter;

    // 201 si la conversion est créée, 200 si elle était déjà reçue
    @PostMapping
    public ResponseEntity<ConversionResDto> declare(@AuthenticationPrincipal CurrentUser user,
                                                    @Valid @RequestBody PostbackReqDto request) {
        // US7 : la limite est vérifiée AVANT le traitement (429 si dépassée)
        rateLimiter.check(user.profileId());

        PostbackResult result = conversionService.declare(user.profileId(), request);
        HttpStatus status = result.created() ? HttpStatus.CREATED : HttpStatus.OK;
        return ResponseEntity.status(status).body(result.conversion());
    }
}