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
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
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
@EnableMethodSecurity   // active @PreAuthorize (propriété des profils)
public class SecurityConfig {

    @Bean
    public SecurityFilterChain securityFilterChain(
            HttpSecurity http,
            AuthenticationManager authenticationManager,
            @Qualifier("handlerExceptionResolver") HandlerExceptionResolver resolver) throws Exception {

        // 401 et 403 passent par GlobalExceptionHandler : même format ProblemDetail que les autres erreurs
        AuthenticationEntryPoint entryPoint = (request, response, e) ->
                resolver.resolveException(request, response, null, e);
        AccessDeniedHandler deniedHandler = (request, response, e) ->
                resolver.resolveException(request, response, null, e);

        http
                .csrf(csrf -> csrf.disable())
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(auth -> auth
                                // ---- public ----
                                .requestMatchers("/error").permitAll()
                                .requestMatchers("/api/auth/**").permitAll()
                                .requestMatchers(HttpMethod.GET, "/r/**").permitAll()

                                // ---- admin ----
                                .requestMatchers("/api/admin/**").hasRole("ADMIN")
                                .requestMatchers(HttpMethod.POST, "/api/advertisers", "/api/publishers").hasRole("ADMIN")
                                .requestMatchers(HttpMethod.GET, "/api/advertisers", "/api/publishers").hasRole("ADMIN")

                                // ---- profils : un profil par id (la propriété est vérifiée par @PreAuthorize) ----
                                .requestMatchers(HttpMethod.GET, "/api/advertisers/*").hasAnyRole("ADMIN", "ADVERTISER")
                                .requestMatchers(HttpMethod.GET, "/api/publishers/*").hasAnyRole("ADMIN", "PUBLISHER")

                                // ---- advertiser ----
                                .requestMatchers(HttpMethod.POST, "/api/offres/**").hasRole("ADVERTISER")
                                .requestMatchers(HttpMethod.PUT, "/api/offres/**").hasRole("ADVERTISER")
                                .requestMatchers(HttpMethod.PATCH, "/api/campaigns/**").hasRole("ADVERTISER")
                                .requestMatchers(HttpMethod.POST, "/api/postbacks").hasRole("ADVERTISER")
                                .requestMatchers(HttpMethod.PATCH, "/api/commissions/**").hasRole("ADVERTISER")
                                .requestMatchers(HttpMethod.GET, "/api/campaigns/stats", "/api/campaigns/*/stats").hasRole("ADVERTISER")
                                .requestMatchers(HttpMethod.POST, "/api/tags").hasAnyRole("ADVERTISER", "ADMIN")

                                // ---- publisher ----
                                .requestMatchers(HttpMethod.POST, "/api/campaigns/*/participations").hasRole("PUBLISHER")
                                .requestMatchers(HttpMethod.GET, "/api/participations/stats").hasRole("PUBLISHER")

                                // ---- publisher + advertiser ----
                                .requestMatchers(HttpMethod.GET, "/api/commissions").hasAnyRole("PUBLISHER", "ADVERTISER")

                                // Actuator : les sondes health sont publiques (Docker, Kubernetes),
                                // le reste est réservé à l'admin
                                .requestMatchers("/actuator/health", "/actuator/health/**").permitAll()
                                .requestMatchers("/actuator/**").hasRole("ADMIN")

                                // ---- tout le reste : connecté avec un access token valide ----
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

    // un seul AuthenticationManager : email + mot de passe pour le login, JWT pour les autres requêtes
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

    // le token devient un CurrentUser (accountId, profileId, rôle) : c'est le "principal" des contrôleurs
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