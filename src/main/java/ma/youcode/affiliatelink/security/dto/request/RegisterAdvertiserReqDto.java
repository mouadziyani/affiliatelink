package ma.youcode.affiliatelink.security.dto.request;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import org.hibernate.validator.constraints.URL;

public record RegisterAdvertiserReqDto(
        @NotBlank
        @Email
        @Size(max = 255)
        String email,
        @NotBlank
        @Size(min = 8, max = 100)
        String password,
        @NotBlank
        @Size(min = 2, max = 255)
        String companyName,
        @NotBlank
        @Size(max = 255)
        String sector,
        @NotBlank
        @URL
        @Size(max = 255)
        String website
) {
}
