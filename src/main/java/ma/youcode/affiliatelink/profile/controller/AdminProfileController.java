package ma.youcode.affiliatelink.profile.controller;

import jakarta.validation.Valid;
import lombok.AllArgsConstructor;
import ma.youcode.affiliatelink.profile.dto.request.ProfileReqDto;
import ma.youcode.affiliatelink.profile.service.inter.ProfileService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/admin/profiles")
@AllArgsConstructor
public class AdminProfileController {
    private final ProfileService profileService;

    @GetMapping
    public ResponseEntity<?> getAllProfiles(){
        return ResponseEntity.ok(profileService.getAll());
    }

    @PatchMapping("/{id}/status")
    public ResponseEntity<?> updateStatues(@PathVariable Long id , @Valid @RequestBody ProfileReqDto dto){
        profileService.update(id , dto);
        return ResponseEntity.noContent().build();
    }
}
