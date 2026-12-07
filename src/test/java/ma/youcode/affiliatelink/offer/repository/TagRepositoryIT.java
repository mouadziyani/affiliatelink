package ma.youcode.affiliatelink.offer.repository;

import ma.youcode.affiliatelink.offer.entity.Offer;
import ma.youcode.affiliatelink.offer.entity.Tag;
import ma.youcode.affiliatelink.offer.enums.OfferNiche;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.dao.DataIntegrityViolationException;
import org.testcontainers.postgresql.PostgreSQLContainer;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
class TagRepositoryIT {

    @ServiceConnection
    static PostgreSQLContainer postgres = new PostgreSQLContainer("postgres:17-alpine");

    @Autowired
    private TagRepository tagRepository;

    @Autowired
    private OfferRepository offerRepository;

    private Offer saveOfferWith(Tag tag) {
        Offer offer = Offer.builder()
                .advertiserId(1L)
                .title("Offer")
                .description("Description")
                .landingUrl("https://example.com")
                .offerNiche(OfferNiche.TECH)
                .build();
        offer.getTags().add(tag);
        return offerRepository.saveAndFlush(offer);
    }

    @Test
    void sameTag_isSharedBetweenOffers() {
        Tag tag = tagRepository.saveAndFlush(new Tag("shared"));

        Offer first = saveOfferWith(tag);
        Offer second = saveOfferWith(tagRepository.findByName("shared").orElseThrow());

        assertThat(first.getTags()).extracting(Tag::getId).containsExactly(tag.getId());
        assertThat(second.getTags()).extracting(Tag::getId).containsExactly(tag.getId());
    }

    @Test
    void duplicateTagName_isRejectedByDatabase() {
        tagRepository.saveAndFlush(new Tag("duplicate"));

        assertThatThrownBy(() -> tagRepository.saveAndFlush(new Tag("duplicate")))
                .isInstanceOf(DataIntegrityViolationException.class);
    }
}
