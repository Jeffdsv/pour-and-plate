package se.svent.tasting.security;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.config.annotation.authentication.configuration.AuthenticationConfiguration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.crypto.factory.PasswordEncoderFactories;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.HttpStatusEntryPoint;
import org.springframework.security.web.authentication.logout.HttpStatusReturningLogoutSuccessHandler;

// all security settings for the api
@Configuration
public class SecurityConfig {

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        http
                // who may call what, checked from top to bottom
                // who may call what, checked from top to bottom, the first rule that matches wins
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers("/api/auth/login", "/actuator/health/**", "/error").permitAll()
                        // the api documentation, only reachable locally because the backend is internal on azure
                        .requestMatchers("/swagger-ui.html", "/swagger-ui/**", "/v3/api-docs/**").permitAll()
                        // a friend with a link is not logged in yet, so checking and accepting must be open
                        .requestMatchers(HttpMethod.GET, "/api/invites/*").permitAll()
                        .requestMatchers(HttpMethod.POST, "/api/invites/*/accept").permitAll()
                        // only the admin can make new links
                        .requestMatchers(HttpMethod.POST, "/api/invites").hasRole("ADMIN")
                        // the admin pages, like approving places the ai found
                        .requestMatchers("/api/admin/**").hasRole("ADMIN")
                        // everyone can look around without an account: the map, the wine pages and the lists
                        // saving, friends and new ai searches still need a login, the controllers check that
                        .requestMatchers(HttpMethod.GET, "/api/places/**", "/api/wine/gems",
                                "/api/wine/pairing/**", "/api/collections/**", "/api/news").permitAll()
                        .requestMatchers(HttpMethod.POST, "/api/wine/pairing/colour",
                                "/api/wine/pairing/bottles").permitAll()
                        .requestMatchers("/api/**").authenticated()
                        .anyRequest().denyAll())

                // protection against csrf attacks, made for a react app that uses cookies
                .csrf(csrf -> csrf.spa())

                // answer 401 instead of showing springs own login page
                .exceptionHandling(e -> e.authenticationEntryPoint(new HttpStatusEntryPoint(HttpStatus.UNAUTHORIZED)))

                // POST /api/auth/logout ends the session and answers 200
                .logout(logout -> logout
                        .logoutUrl("/api/auth/logout")
                        .logoutSuccessHandler(new HttpStatusReturningLogoutSuccessHandler()));

        return http.build();
    }

    // turns a password into a hash with bcrypt, and checks a password against a hash at login
    @Bean
    public PasswordEncoder passwordEncoder() {
        return PasswordEncoderFactories.createDelegatingPasswordEncoder();
    }

    // the object that checks username and password, used by AuthController
    @Bean
    public AuthenticationManager authenticationManager(AuthenticationConfiguration config) throws Exception {
        return config.getAuthenticationManager();
    }
}