package ma.youcode.affiliatelink.affiliate.service;

import ma.youcode.affiliatelink.affiliate.entity.CampaignBudget;
import ma.youcode.affiliatelink.affiliate.entity.Click;
import ma.youcode.affiliatelink.affiliate.entity.Commission;
import ma.youcode.affiliatelink.affiliate.entity.Participation;
import ma.youcode.affiliatelink.offer.CampaignInfo;
import ma.youcode.affiliatelink.affiliate.config.AffiliateProperties;

import java.time.Duration;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;

// données communes : Salma (advertiser 10), Karim (advertiser 20), Youssef (publisher 30)
final class AffiliateTestData {

    static final Long SALMA = 10L;
    static final Long KARIM = 20L;
    static final Long YOUSSEF = 30L;

    private AffiliateTestData() {
    }

    // les mêmes règles qu'en production, avec une limite de 3 postbacks pour les tests
    static AffiliateProperties properties() {
        return properties("secret");
    }

    static AffiliateProperties properties(String ipHashSecret) {
        return new AffiliateProperties("http://localhost:8080", ipHashSecret,
                Duration.ofDays(30), Duration.ofMinutes(10), 3);
    }

    static CampaignInfo campaign(String model, String payoutValue, String status) {
        return new CampaignInfo(3L, SALMA, "https://shop.ma/serum", status, model,
                new BigDecimal(payoutValue), new BigDecimal("1000"));
    }

    static Participation participation(boolean active) {
        Participation participation = new Participation();
        participation.setId(7L);
        participation.setPublisherId(YOUSSEF);
        participation.setCampaignId(3L);
        participation.setCode("code-123");
        participation.setActive(active);
        return participation;
    }

    static Click click(LocalDateTime createdAt) {
        Click click = new Click();
        click.setId(UUID.randomUUID());
        click.setParticipationId(7L);
        click.setCampaignId(3L);
        click.setIpHash("hash");
        click.setBillable(true);
        click.setCreatedAt(createdAt);
        return click;
    }

    static Commission commission() {
        Commission commission = new Commission();
        commission.setId(1L);
        commission.setCampaignId(3L);
        commission.setPublisherId(YOUSSEF);
        commission.setAdvertiserId(SALMA);
        commission.setAmount(new BigDecimal("50"));
        return commission;
    }

    static CampaignBudget budget(String total, String engaged) {
        CampaignBudget budget = new CampaignBudget();
        budget.setCampaignId(3L);
        budget.setTotal(new BigDecimal(total));
        budget.setEngaged(new BigDecimal(engaged));
        return budget;
    }
}
