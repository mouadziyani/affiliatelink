package ma.youcode.affiliatelink.offer.service.impl;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import ma.youcode.affiliatelink.offer.dto.request.OfferReqDto;
import ma.youcode.affiliatelink.offer.dto.response.OfferResDto;
import ma.youcode.affiliatelink.offer.entity.Offer;
import ma.youcode.affiliatelink.offer.entity.Tag;
import ma.youcode.affiliatelink.offer.enums.OfferNiche;
import ma.youcode.affiliatelink.offer.mapper.OfferMapper;
import ma.youcode.affiliatelink.offer.repository.OfferRepository;
import ma.youcode.affiliatelink.offer.repository.TagRepository;
import ma.youcode.affiliatelink.offer.service.inter.OfferService;
import ma.youcode.affiliatelink.profile.AdvertiserApi;
import ma.youcode.affiliatelink.shared.exception.ConflictException;
import ma.youcode.affiliatelink.shared.exception.ResourceNotFoundException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.LinkedHashSet;
import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class OfferServicesImp implements OfferService {
    private final OfferRepository offerRepository;
    private final TagRepository tagRepository;
    private final AdvertiserApi advertiserApi;
    private final OfferMapper mapper;

    @Override
    @Transactional
    public OfferResDto createOffer(Long advertiserId, OfferReqDto dto) {
        requireActiveAdvertiser(advertiserId);
        if (offerRepository.existsByAdvertiserIdAndTitle(advertiserId, dto.title()))
            throw new ConflictException("Advertiser already has an offer with this title");

        Offer offer = mapper.toEntity(dto);
        offer.setAdvertiserId(advertiserId);
        setTags(offer, dto.tags());
        Offer saved = offerRepository.save(offer);
        log.info("Offer {} created by advertiser {}", saved.getId(), advertiserId);
        return mapper.toDto(saved);
    }

    @Override
    @Transactional(readOnly = true)
    public Page<OfferResDto> search(OfferNiche niche, Long advertiserId, String tag, String keyword, Pageable pageable) {
        String normalizedTag = tag == null || tag.isBlank() ? null : tag.trim().toLowerCase();
        String normalizedKeyword = keyword == null || keyword.isBlank() ? null : keyword.trim();
        return offerRepository.search(niche, advertiserId, normalizedTag, normalizedKeyword, pageable)
                .map(mapper::toDto);
    }

    @Override
    @Transactional(readOnly = true)
    public OfferResDto getOfferById(Long id) {
        return offerRepository.findById(id)
                .map(mapper::toDto)
                .orElseThrow(() -> new ResourceNotFoundException("Offer with id " + id + " not found"));
    }

    @Override
    @Transactional
    public OfferResDto updateOffer(Long id, Long advertiserId, OfferReqDto dto) {
        Offer offer = offerRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Offer with id " + id + " not found"));

        if (!offer.getAdvertiserId().equals(advertiserId)) {
            log.warn("Advertiser {} tried to modify offer {} of another advertiser", advertiserId, id);
            throw new AccessDeniedException("You can only modify your own offers");   // → 403
        }

        requireActiveAdvertiser(advertiserId);
        if (offerRepository.existsByAdvertiserIdAndTitleAndIdNot(advertiserId, dto.title(), id))
            throw new ConflictException("Advertiser already has an offer with this title");

        mapper.updateEntity(dto, offer);
        setTags(offer, dto.tags());
        log.info("Offer {} updated", id);
        return mapper.toDto(offerRepository.save(offer));
    }

    private void requireActiveAdvertiser(Long advertiserId) {
        if (!advertiserApi.existsById(advertiserId)) throw new ResourceNotFoundException("Advertiser not found");
        if (!advertiserApi.isActive(advertiserId)) throw new ConflictException("Advertiser account must be active");
    }

    private void setTags(Offer offer, List<String> rawTags) {
        offer.getTags().clear();
        if (rawTags == null) return;
        LinkedHashSet<String> names = new LinkedHashSet<>();
        for (String rawTag : rawTags) names.add(rawTag.trim().toLowerCase());
        for (String name : names) {
            Tag tag = tagRepository.findByName(name).orElseGet(() -> tagRepository.save(new Tag(name)));
            offer.getTags().add(tag);
        }
    }
}