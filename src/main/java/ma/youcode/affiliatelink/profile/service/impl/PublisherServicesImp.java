package ma.youcode.affiliatelink.profile.service.impl;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import ma.youcode.affiliatelink.profile.dto.request.PublisherReqDto;
import ma.youcode.affiliatelink.profile.dto.response.PublisherResDto;
import ma.youcode.affiliatelink.profile.entity.Publisher;
import ma.youcode.affiliatelink.profile.mapper.ProfileMapper;
import ma.youcode.affiliatelink.profile.repository.ProfileRepository;
import ma.youcode.affiliatelink.profile.repository.PublisherRepository;
import ma.youcode.affiliatelink.profile.service.inter.PublisherService;
import ma.youcode.affiliatelink.shared.exception.ConflictException;
import ma.youcode.affiliatelink.shared.exception.ResourceNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class PublisherServicesImp implements PublisherService {

    private final PublisherRepository publisherRepository;
    private final ProfileRepository profileRepository;
    private final ProfileMapper mapper;

    @Override
    @Transactional
    public PublisherResDto createPub(PublisherReqDto dto) {
        // l'email est unique sur toute la plateforme (advertisers + publishers)
        if (profileRepository.existsByEmail(dto.email())) {
            log.warn("Publisher creation refused: email already used");
            throw new ConflictException("Email is already in use");
        }

        Publisher saved = publisherRepository.save(mapper.toEntity(dto));
        log.info("Publisher profile {} created", saved.getId());
        return mapper.toDto(saved);
    }

    @Override
    @Transactional(readOnly = true)
    public List<PublisherResDto> getAllPublisher() {
        return mapper.toPublisherDtos(publisherRepository.findAll());
    }

    @Override
    @Transactional(readOnly = true)
    public PublisherResDto getPublisherById(Long id) {
        return publisherRepository.findById(id)
                .map(mapper::toDto)
                .orElseThrow(() -> new ResourceNotFoundException("Publisher not found"));
    }
}