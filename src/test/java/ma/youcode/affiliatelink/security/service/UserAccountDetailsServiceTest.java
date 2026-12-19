package ma.youcode.affiliatelink.security.service;

import ma.youcode.affiliatelink.profile.ProfileApi;
import ma.youcode.affiliatelink.security.entity.UserAccount;
import ma.youcode.affiliatelink.security.enums.Role;
import ma.youcode.affiliatelink.security.repository.UserAccountRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UsernameNotFoundException;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class UserAccountDetailsServiceTest {

    @Mock
    private UserAccountRepository userRepository;
    @Mock
    private ProfileApi profileApi;

    @InjectMocks
    private UserAccountDetailsService service;

    private UserAccount account(Role role) {
        return UserAccount.builder().id(1L).email("u@test.ma").password("hash").role(role).profileId(5L).build();
    }

    @Test
    void load_activeProfile_isEnabledWithRole() {
        when(userRepository.findByEmail("u@test.ma")).thenReturn(Optional.of(account(Role.PUBLISHER)));
        when(profileApi.isActive(5L)).thenReturn(true);

        UserDetails details = service.loadUserByUsername("u@test.ma");

        assertThat(details.isEnabled()).isTrue();
        assertThat(details.getAuthorities()).extracting("authority").containsExactly("ROLE_PUBLISHER");
    }

    @Test
    void load_pendingProfile_isDisabled() {
        when(userRepository.findByEmail("u@test.ma")).thenReturn(Optional.of(account(Role.ADVERTISER)));
        when(profileApi.isActive(5L)).thenReturn(false);

        assertThat(service.loadUserByUsername("u@test.ma").isEnabled()).isFalse();
    }

    @Test
    void load_admin_isEnabledWithoutProfileCheck() {
        when(userRepository.findByEmail("u@test.ma")).thenReturn(Optional.of(account(Role.ADMIN)));

        assertThat(service.loadUserByUsername("u@test.ma").isEnabled()).isTrue();
        verifyNoInteractions(profileApi);
    }

    @Test
    void load_unknownEmail_throwsUsernameNotFound() {
        when(userRepository.findByEmail("x@test.ma")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.loadUserByUsername("x@test.ma")).isInstanceOf(UsernameNotFoundException.class);
    }
}
