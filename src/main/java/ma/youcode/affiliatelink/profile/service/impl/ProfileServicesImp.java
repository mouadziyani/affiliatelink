package ma.youcode.affiliatelink.profile.service.impl;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import ma.youcode.affiliatelink.profile.ProfileSuspended;
import ma.youcode.affiliatelink.profile.dto.request.ProfileReqDto;
import ma.youcode.affiliatelink.profile.dto.response.ProfileResDto;
import ma.youcode.affiliatelink.profile.entity.Profile;
import ma.youcode.affiliatelink.profile.enums.ProfileStatue;
import ma.youcode.affiliatelink.profile.mapper.ProfileMapper;
import ma.youcode.affiliatelink.profile.repository.ProfileRepository;
import ma.youcode.affiliatelink.profile.service.inter.ProfileService;
import ma.youcode.affiliatelink.shared.exception.ResourceNotFoundException;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class ProfileServicesImp implements ProfileService {

    private final ProfileRepository profileRepository;
    private final ApplicationEventPublisher eventPublisher;
    private final ProfileMapper mapper;

    @Override
    @Transactional
    public ProfileResDto update(Long id, ProfileReqDto dto) {
        Profile profile = profileRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Profile not found"));

        ProfileStatue newStatus = dto.statue();
        try {
            profile.changeStatus(newStatus);
        } catch (IllegalStateException e) {
            log.warn("Profile {} transition to {} refused", id, newStatus);
            throw e;
        }
        profileRepository.save(profile);
        log.info("Profile {} is now {}", id, profile.getStatus());

        if (newStatus == ProfileStatue.SUSPENDED) {
            eventPublisher.publishEvent(new ProfileSuspended(profile.getId()));
            log.info("Profile {} suspended: ProfileSuspended published", id);
        }

        return mapper.toDto(profile);
    }

    @Override
    @Transactional(readOnly = true)
    public List<ProfileResDto> getAll() {
        return mapper.toProfileDtos(profileRepository.findAll());
    }
}