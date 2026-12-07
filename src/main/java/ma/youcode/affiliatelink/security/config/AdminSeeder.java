package ma.youcode.affiliatelink.security.config;

import ma.youcode.affiliatelink.security.entity.UserAccount;
import ma.youcode.affiliatelink.security.enums.Role;
import ma.youcode.affiliatelink.security.repository.UserAccountRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

@Component
public class AdminSeeder implements CommandLineRunner {
    private final UserAccountRepository repository;
    private final PasswordEncoder passwordEncoder;
    private final String email;
    private final String password;

    public AdminSeeder(UserAccountRepository repository,
                       PasswordEncoder passwordEncoder,
                       @Value("${admin.email}") String email,
                       @Value("${admin.password}") String password) {
        this.repository = repository;
        this.passwordEncoder = passwordEncoder;
        this.email = email;
        this.password = password;
    }

    @Override
    public void run(String... args) {
        if (!repository.existsByEmail(email)) {
            repository.save(UserAccount.builder()
                    .email(email)
                    .password(passwordEncoder.encode(password))
                    .role(Role.ADMIN)
                    .build());
        }
    }
}
