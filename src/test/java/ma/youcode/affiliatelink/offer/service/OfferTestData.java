package ma.youcode.affiliatelink.offer.service;

import ma.youcode.affiliatelink.offer.dto.request.CampaignReqDto;
import ma.youcode.affiliatelink.offer.dto.request.OfferReqDto;
import ma.youcode.affiliatelink.offer.entity.Campaign;
import ma.youcode.affiliatelink.offer.entity.Offer;
import ma.youcode.affiliatelink.offer.enums.OfferNiche;
import ma.youcode.affiliatelink.offer.enums.PayoutModel;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

// données communes aux tests du module offer : Salma (advertiser 10) et Karim (advertiser 20)
final class OfferTestData {

    static final Long SALMA = 10L;
    static final Long KARIM = 20L;

    private OfferTestData() {
    }

    static Offer offer(Long id, Long advertiserId) {
        return Offer.builder().id(id).advertiserId(advertiserId).title("Sérum").description("Sérum éclat")
                .landingUrl("https://shop.ma").offerNiche(OfferNiche.BEAUTY).build();
    }

    static OfferReqDto offerRequest(List<String> tags) {
        return new OfferReqDto("Sérum", "Sérum éclat", "https://shop.ma", OfferNiche.BEAUTY, tags);
    }

    static CampaignReqDto campaignRequest(PayoutModel model, String value) {
        return new CampaignReqDto("Lancement", LocalDate.now(), LocalDate.now().plusDays(30),
                new BigDecimal("1000"), model, new BigDecimal(value));
    }

    static Campaign campaign(Offer offer) {
        Campaign campaign = Campaign.builder().name("Lancement").startDate(LocalDate.now())
                .endDate(LocalDate.now().plusDays(30)).budget(new BigDecimal("1000"))
                .payoutModel(PayoutModel.CPC).payoutValue(new BigDecimal("2")).build();
        offer.addCampaign(campaign);
        return campaign;
    }
}
