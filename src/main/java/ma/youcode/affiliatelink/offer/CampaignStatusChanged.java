package ma.youcode.affiliatelink.offer;

public record CampaignStatusChanged(Long campaignId, String status) {
    public boolean isActive() {
        return "ACTIVE".equals(status);
    }
}