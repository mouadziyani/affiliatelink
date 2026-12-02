package ma.youcode.affiliatelink.offer.service;

import ma.youcode.affiliatelink.offer.dto.request.TagReqDto;
import ma.youcode.affiliatelink.offer.dto.response.TagResDto;
import ma.youcode.affiliatelink.offer.entity.Tag;
import ma.youcode.affiliatelink.offer.repository.TagRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class TagServicesTest {

    @Mock
    private TagRepository tagRepository;

    @InjectMocks
    private TagServices tagServices;

    @Test
    void create_newTag_isSavedInLowercase() {
        when(tagRepository.findByName("travel")).thenReturn(Optional.empty());
        when(tagRepository.save(any(Tag.class))).thenAnswer(call -> call.getArgument(0));

        TagResDto created = tagServices.create(new TagReqDto("  Travel "));

        assertThat(created.name()).isEqualTo("travel");
        verify(tagRepository).save(any(Tag.class));
    }

    @Test
    void create_existingTag_isNotDuplicated() {
        when(tagRepository.findByName("travel")).thenReturn(Optional.of(new Tag("travel")));

        TagResDto created = tagServices.create(new TagReqDto("TRAVEL"));

        assertThat(created.name()).isEqualTo("travel");
        verify(tagRepository, never()).save(any());
    }
}
