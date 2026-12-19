package ma.youcode.affiliatelink;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;

import java.util.HashMap;
import java.util.Map;

@SpringBootApplication
@ConfigurationPropertiesScan
public class AffiliatelinkApplication {

    public static void main(String[] args) {
        SpringApplication.run(AffiliatelinkApplication.class, args);
    }

}
