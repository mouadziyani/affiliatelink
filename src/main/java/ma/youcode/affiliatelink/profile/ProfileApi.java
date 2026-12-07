package ma.youcode.affiliatelink.profile;

public interface ProfileApi {
    boolean isActiveAdvertiser(Long advertiserId);

    boolean isActive(Long profileId);

    Long createAdvertiser(String email, String companyName, String sector , String website);

    Long createPublisher(String email, String firstName, String lastName, String niche, String bio, String country);
}
