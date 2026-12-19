package ma.youcode.affiliatelink.affiliate.service;

import ma.youcode.affiliatelink.affiliate.config.AffiliateProperties;
import org.springframework.stereotype.Component;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;

@Component
public class IpHasher {

    private final String secret;

    public IpHasher(AffiliateProperties properties) {
        this.secret = properties.ipHashSecret();
    }

    public String hash(String ip) {
        try {
            MessageDigest sha256 = MessageDigest.getInstance("SHA-256");
            byte[] bytes = sha256.digest((secret + ip).getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(bytes);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }
}