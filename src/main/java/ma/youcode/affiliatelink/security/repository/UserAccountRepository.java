package ma.youcode.affiliatelink.security.repository;

import ma.youcode.affiliatelink.security.entity.UserAccount;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface UserAccountRepository extends JpaRepository<UserAccount, Integer> {

    Optional<UserAccount> findByEmail(String email);
    boolean existsByEmail(String email);
}
