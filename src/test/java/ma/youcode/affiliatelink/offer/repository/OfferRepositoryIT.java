package ma.youcode.affiliatelink.offer.repository;

import ma.youcode.affiliatelink.offer.entity.Offer;
import ma.youcode.affiliatelink.offer.entity.Tag;
import ma.youcode.affiliatelink.offer.enums.OfferNiche;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.testcontainers.postgresql.PostgreSQLContainer;

import static org.assertj.core.api.Assertions.assertThat;

@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
class OfferRepositoryIT {

    @ServiceConnection
    static PostgreSQLContainer postgres = new PostgreSQLContainer("postgres:17-alpine");

    @Autowired
    private OfferRepository offerRepository;

    @Autowired
    private TagRepository tagRepository;

    @BeforeEach
    void saveOffer() {
        Offer offer = Offer.builder()
                .advertiserId(10L)
                .title("Gaming laptop")
                .description("Description")
                .landingUrl("https://example.com")
                .offerNiche(OfferNiche.GAMING)
                .build();
        offer.getTags().add(tagRepository.save(new Tag("pc")));
        offerRepository.saveAndFlush(offer);
    }

    @ParameterizedTest(name = "niche={0} advertiser={1} tag={2} keyword={3}")
    @CsvSource({
            "GAMING,,,",
            ",10,,",
            ",,pc,",
            ",,,LAPTOP",
            "GAMING,10,pc,laptop",
            ",,,"})
    void search_matchingCriteria_findsOffer(OfferNiche niche, Long advertiserId, String tag, String keyword) {
        Page<Offer> result = offerRepository.search(niche, advertiserId, tag, keyword, PageRequest.of(0, 10));

        assertThat(result.getContent()).extracting(Offer::getTitle).containsExactly("Gaming laptop");
    }

    @Test
    void search_nonMatchingCriteria_returnsEmptyPage() {
        Page<Offer> result = offerRepository.search(OfferNiche.BEAUTY, 10L, "pc", "laptop", PageRequest.of(0, 10));

        assertThat(result.getTotalElements()).isZero();
    }
}
