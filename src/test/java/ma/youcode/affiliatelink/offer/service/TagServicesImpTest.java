package ma.youcode.affiliatelink.offer.service;

import ma.youcode.affiliatelink.offer.dto.request.TagReqDto;
import ma.youcode.affiliatelink.offer.entity.Tag;
import ma.youcode.affiliatelink.offer.mapper.OfferMapper;
import ma.youcode.affiliatelink.offer.repository.TagRepository;
import ma.youcode.affiliatelink.offer.service.impl.TagServicesImp;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mapstruct.factory.Mappers;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class TagServicesImpTest {

    @Mock
    private TagRepository repository;
    @Spy
    private OfferMapper mapper = Mappers.getMapper(OfferMapper.class);

    @InjectMocks
    private TagServicesImp service;

    @Test
    void create_newTag_isNormalizedAndSaved() {
        when(repository.findByName("beauty")).thenReturn(Optional.empty());
        when(repository.save(any(Tag.class))).thenAnswer(call -> call.getArgument(0));

        assertThat(service.create(new TagReqDto("  BEAUTY ")).name()).isEqualTo("beauty");
    }

    @Test
    void create_existingTag_isReusedNotDuplicated() {
        when(repository.findByName("beauty")).thenReturn(Optional.of(new Tag("beauty")));

        assertThat(service.create(new TagReqDto("Beauty")).name()).isEqualTo("beauty");
        verify(repository, never()).save(any());
    }

    @Test
    void getAll_returnsEveryTag() {
        when(repository.findAll()).thenReturn(List.of(new Tag("beauty"), new Tag("tech")));

        assertThat(service.getAll()).hasSize(2);
    }
}
