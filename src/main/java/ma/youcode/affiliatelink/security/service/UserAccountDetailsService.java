package ma.youcode.affiliatelink.security.service;

import lombok.RequiredArgsConstructor;
import ma.youcode.affiliatelink.profile.ProfileApi;
import ma.youcode.affiliatelink.security.entity.UserAccount;
import ma.youcode.affiliatelink.security.enums.Role;
import ma.youcode.affiliatelink.security.repository.UserAccountRepository;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class UserAccountDetailsService implements UserDetailsService {
    private final UserAccountRepository userRepository;
    private final ProfileApi profileApi;
    @Override
    public UserDetails loadUserByUsername(String email) {
        UserAccount account = userRepository.findByEmail(email)
                .orElseThrow(() -> new UsernameNotFoundException("User not found"));

        boolean active = account.getRole() == Role.ADMIN || profileApi.isActive(account.getProfileId());

        return User.withUsername(account.getEmail())
                .password(account.getPassword())
                .roles(account.getRole().name())
                .disabled(!active)
                .build();
    }
}
