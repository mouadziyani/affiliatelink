package ma.youcode.affiliatelink.security.config;

import ma.youcode.affiliatelink.security.CurrentUser;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.ProviderManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.authentication.dao.DaoAuthenticationProvider;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationProvider;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.access.AccessDeniedHandler;
import org.springframework.web.servlet.HandlerExceptionResolver;

import java.util.List;

@Configuration
@EnableWebSecurity
public class SecurityConfig {

    @Bean
    public SecurityFilterChain securityFilterChain(
            HttpSecurity http,
            AuthenticationManager authenticationManager,
            @Qualifier("handlerExceptionResolver") HandlerExceptionResolver resolver) throws Exception {
        AuthenticationEntryPoint entryPoint = (request, response, e) ->
                resolver.resolveException(request, response, null, e);
        AccessDeniedHandler deniedHandler = (request, response, e) ->
                resolver.resolveException(request, response, null, e);

        http
                .csrf(csrf -> csrf.disable())
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers("/error").permitAll()
                        .requestMatchers("/api/auth/**").permitAll()
                        .requestMatchers("/api/admin/**").hasRole("ADMIN")
                        .requestMatchers(HttpMethod.GET, "/r/**").permitAll()
                        .requestMatchers(HttpMethod.POST, "/api/advertisers", "/api/publishers").hasRole("ADMIN")
                        .requestMatchers(HttpMethod.GET, "/api/advertisers/**", "/api/publishers/**").hasRole("ADMIN")
                        .requestMatchers(HttpMethod.POST, "/api/offres/**").hasRole("ADVERTISER")
                        .requestMatchers(HttpMethod.PUT, "/api/offres/**").hasRole("ADVERTISER")
                        .requestMatchers(HttpMethod.PATCH, "/api/campaigns/**").hasRole("ADVERTISER")
                        .requestMatchers(HttpMethod.POST, "/api/tags").hasAnyRole("ADVERTISER", "ADMIN")
                        .requestMatchers(HttpMethod.POST, "/api/campaigns/*/participations").hasRole("PUBLISHER")
                        .requestMatchers(HttpMethod.POST, "/api/postbacks").hasRole("ADVERTISER")
                        .requestMatchers(HttpMethod.PATCH, "/api/commissions/**").hasRole("ADVERTISER")
                        .requestMatchers(HttpMethod.GET, "/api/participations/stats").hasRole("PUBLISHER")
                        .requestMatchers(HttpMethod.GET, "/api/campaigns/stats", "/api/campaigns/*/stats").hasRole("ADVERTISER")
                        .requestMatchers(HttpMethod.GET, "/api/commissions").hasAnyRole("PUBLISHER", "ADVERTISER")
                        .anyRequest().authenticated()
                )
                .oauth2ResourceServer(oauth -> oauth
                        .jwt(jwt -> jwt.authenticationManager(authenticationManager))
                        .authenticationEntryPoint(entryPoint)
                        .accessDeniedHandler(deniedHandler)
                )
                .exceptionHandling(ex -> ex
                        .authenticationEntryPoint(entryPoint)
                        .accessDeniedHandler(deniedHandler)
                );
        return http.build();
    }
    @Bean
    public AuthenticationManager authenticationManager(UserDetailsService userDetailsService,
                                                       PasswordEncoder passwordEncoder,
                                                       JwtDecoder jwtDecoder) {
        DaoAuthenticationProvider loginProvider = new DaoAuthenticationProvider(userDetailsService);
        loginProvider.setPasswordEncoder(passwordEncoder);

        JwtAuthenticationProvider jwtProvider = new JwtAuthenticationProvider(jwtDecoder);
        jwtProvider.setJwtAuthenticationConverter(this::toAuthentication);

        return new ProviderManager(loginProvider, jwtProvider);
    }
    private UsernamePasswordAuthenticationToken toAuthentication(Jwt jwt) {
        String profileId = jwt.getClaimAsString("profileId");

        CurrentUser user = new CurrentUser(
                Long.valueOf(jwt.getSubject()),
                profileId == null ? null : Long.valueOf(profileId),
                jwt.getClaimAsString("role"));

        var authorities = List.of(new SimpleGrantedAuthority("ROLE_" + user.role()));
        return new UsernamePasswordAuthenticationToken(user, null, authorities);
    }

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }
}