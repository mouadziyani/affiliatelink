package ma.youcode.affiliatelink.affiliate.controller;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import ma.youcode.affiliatelink.affiliate.dto.request.PostbackReqDto;
import ma.youcode.affiliatelink.affiliate.dto.response.ConversionResDto;
import ma.youcode.affiliatelink.affiliate.dto.response.PostbackResult;
import ma.youcode.affiliatelink.affiliate.service.ConversionService;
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

    @PostMapping
    public ResponseEntity<ConversionResDto> declare(@AuthenticationPrincipal CurrentUser user,
                                                    @Valid @RequestBody PostbackReqDto request) {
        PostbackResult result = conversionService.declare(user.profileId(), request);
        HttpStatus status = result.created() ? HttpStatus.CREATED : HttpStatus.OK;
        return ResponseEntity.status(status).body(result.conversion());
    }
}