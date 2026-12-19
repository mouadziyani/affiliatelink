package ma.youcode.affiliatelink.profile.controller;

import jakarta.validation.Valid;
import lombok.AllArgsConstructor;
import ma.youcode.affiliatelink.profile.dto.request.AdvertiserReqDto;
import ma.youcode.affiliatelink.profile.dto.response.AdvertiserResDto;
import ma.youcode.affiliatelink.profile.service.inter.AdvertiserService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.security.access.prepost.PreAuthorize;

import java.util.List;

@RestController
@RequestMapping("/api/advertisers")
@AllArgsConstructor
public class AdvertiserController {
    private final AdvertiserService advertiserService;

    @PostMapping
    public ResponseEntity<AdvertiserResDto> createAdvertiser(@Valid @RequestBody AdvertiserReqDto dto){
        AdvertiserResDto advertiser = advertiserService.createAdvertiser(dto);

        return ResponseEntity.status(HttpStatus.CREATED).body(advertiser);
    }

    @GetMapping
    public ResponseEntity<?> getAllAdvertiser(){
        List<AdvertiserResDto> advertiserResDtos = advertiserService.getAllAdvertisers();
        return ResponseEntity.ok(advertiserResDtos);
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN') or principal.profileId() == #id")
    public ResponseEntity<AdvertiserResDto> getAllById(@PathVariable Long id){
        AdvertiserResDto advertiserResDto = advertiserService.getAdvertiserById(id);
        return ResponseEntity.ok(advertiserResDto);
    }

}
