package ma.youcode.affiliatelink.profile.repository;

import ma.youcode.affiliatelink.profile.entity.Advertiser;
import ma.youcode.affiliatelink.profile.enums.ProfileStatue;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.dao.DataIntegrityViolationException;
import org.testcontainers.postgresql.PostgreSQLContainer;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
class AdvertiserRepositoryIT {

    @ServiceConnection
    static PostgreSQLContainer postgres = new PostgreSQLContainer("postgres:17-alpine");

    @Autowired
    private AdvertiserRepository advertiserRepository;

    private Advertiser advertiser(String email, ProfileStatue status) {
        return Advertiser.builder()
                .email(email)
                .companyName("Company " + UUID.randomUUID())
                .sector("tech")
                .website("https://example.com")
                .status(status)
                .build();
    }

    @Test
    void existsByIdAndStatus_activeAdvertiser_returnsTrue() {
        Advertiser saved = advertiserRepository.saveAndFlush(advertiser("active@example.com", ProfileStatue.ACTIVE));

        boolean active = advertiserRepository.existsByIdAndStatus(saved.getId(), ProfileStatue.ACTIVE);

        assertThat(active).isTrue();
    }

    @Test
    void saveAndFlush_duplicateEmail_isRejectedByDatabase() {
        advertiserRepository.saveAndFlush(advertiser("same@example.com", ProfileStatue.PENDING));

        assertThatThrownBy(() -> advertiserRepository.saveAndFlush(advertiser("same@example.com", ProfileStatue.PENDING)))
                .isInstanceOf(DataIntegrityViolationException.class);
    }
}
