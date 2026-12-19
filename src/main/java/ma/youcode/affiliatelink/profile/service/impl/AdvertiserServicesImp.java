package ma.youcode.affiliatelink.profile.service.impl;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import ma.youcode.affiliatelink.profile.dto.request.AdvertiserReqDto;
import ma.youcode.affiliatelink.profile.dto.response.AdvertiserResDto;
import ma.youcode.affiliatelink.profile.entity.Advertiser;
import ma.youcode.affiliatelink.profile.mapper.ProfileMapper;
import ma.youcode.affiliatelink.profile.repository.AdvertiserRepository;
import ma.youcode.affiliatelink.profile.repository.ProfileRepository;
import ma.youcode.affiliatelink.profile.service.inter.AdvertiserService;
import ma.youcode.affiliatelink.shared.exception.ConflictException;
import ma.youcode.affiliatelink.shared.exception.ResourceNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class AdvertiserServicesImp implements AdvertiserService {

    private final AdvertiserRepository advertiserRepository;
    private final ProfileRepository profileRepository;
    private final ProfileMapper mapper;

    @Override
    @Transactional
    public AdvertiserResDto createAdvertiser(AdvertiserReqDto dto) {
        // l'email est unique sur toute la plateforme (advertisers + publishers)
        if (profileRepository.existsByEmail(dto.email())) {
            log.warn("Advertiser creation refused: email already used");
            throw new ConflictException("Email is already in use");
        }

        Advertiser saved = advertiserRepository.save(mapper.toEntity(dto));
        log.info("Advertiser profile {} created", saved.getId());
        return mapper.toDto(saved);
    }

    @Override
    @Transactional(readOnly = true)
    public List<AdvertiserResDto> getAllAdvertisers() {
        return mapper.toAdvertiserDtos(advertiserRepository.findAll());
    }

    @Override
    @Transactional(readOnly = true)
    public AdvertiserResDto getAdvertiserById(Long id) {
        return advertiserRepository.findById(id)
                .map(mapper::toDto)
                .orElseThrow(() -> new ResourceNotFoundException("Advertiser not found"));
    }
}