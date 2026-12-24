package ma.youcode.affiliatelink.offer.service.impl;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import ma.youcode.affiliatelink.offer.dto.request.TagReqDto;
import ma.youcode.affiliatelink.offer.dto.response.TagResDto;
import ma.youcode.affiliatelink.offer.entity.Tag;
import ma.youcode.affiliatelink.offer.mapper.OfferMapper;
import ma.youcode.affiliatelink.offer.repository.TagRepository;
import ma.youcode.affiliatelink.offer.service.inter.TagService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class TagServicesImp implements TagService {
    private final TagRepository repository;
    private final OfferMapper mapper;

    @Override
    @Transactional
    public TagResDto create(TagReqDto dto) {
        String name = dto.name().trim().toLowerCase();
        Tag tag = repository.findByName(name).orElseGet(() -> {
            log.info("Tag '{}' created", name);
            return repository.save(new Tag(name));
        });
        return mapper.toDto(tag);
    }

    @Override
    @Transactional(readOnly = true)
    public List<TagResDto> getAll() {
        return mapper.toTagDtos(repository.findAll());
    }
}