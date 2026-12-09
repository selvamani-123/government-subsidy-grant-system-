package com.subsidy.platform.security;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
import org.springframework.security.oauth2.server.resource.authentication.JwtGrantedAuthoritiesConverter;
import org.springframework.security.web.SecurityFilterChain;

@Configuration
public class SecurityConfig {

    private static final String ADMIN = "ADMINISTRATOR";
    private static final String FIELD = "FIELD_OFFICER";
    private static final String DISTRICT = "DISTRICT_OFFICER";
    private static final String FINANCE = "FINANCE_APPROVER";
    private static final String BENEFICIARY = "BENEFICIARY";

    @Bean
    public SecurityFilterChain filterChain(HttpSecurity http) throws Exception {
        http.csrf(AbstractHttpConfigurer::disable) // token-based API, no cookies, so CSRF does not apply
                .sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(auth -> auth
                        // Public
                        .requestMatchers(HttpMethod.POST, "/api/auth/login").permitAll()
                        .requestMatchers(HttpMethod.POST, "/api/public/track").permitAll()

                        // External systems: protected by API key inside IntegrationController       // NEW
                        .requestMatchers("/api/integration/**").permitAll()                           // NEW
                        .requestMatchers("/api/v1/**").permitAll()

                        // Intake
                        .requestMatchers(HttpMethod.POST, "/api/beneficiaries").hasAnyRole(FIELD, DISTRICT, ADMIN, BENEFICIARY)
                        .requestMatchers(HttpMethod.POST, "/api/applications").hasAnyRole(FIELD, DISTRICT, ADMIN, BENEFICIARY)
                        .requestMatchers(HttpMethod.POST, "/api/applications/*/score").hasAnyRole(DISTRICT, ADMIN)
                        .requestMatchers(HttpMethod.POST, "/api/applications/*/documents").hasAnyRole(FIELD, DISTRICT, ADMIN, BENEFICIARY) // NEW

                        // Field verification
                        .requestMatchers("/api/verification/**").hasRole(FIELD)

                        // District review
                        .requestMatchers(HttpMethod.POST, "/api/applications/*/review").hasRole(DISTRICT)

                        // Finance
                        .requestMatchers(HttpMethod.POST, "/api/applications/*/finance-decision").hasRole(FINANCE)
                        .requestMatchers(HttpMethod.POST, "/api/installments/*/pay").hasRole(FINANCE)

                        // Compliance
                        .requestMatchers(HttpMethod.POST, "/api/installments/*/proof").hasAnyRole(BENEFICIARY, FIELD)
                        .requestMatchers(HttpMethod.POST, "/api/compliance/submissions/*/verify").hasRole(DISTRICT)
                        .requestMatchers(HttpMethod.POST, "/api/compliance/check-overdue").hasRole(ADMIN)

                        // Scheme setup, rules, lifecycle and budgets
                        .requestMatchers(HttpMethod.POST, "/api/schemes/**").hasRole(ADMIN)

                        // Analytics
                        .requestMatchers("/api/analytics/**").hasAnyRole(ADMIN, FINANCE, DISTRICT)

                        // Every other API call needs a valid token
                        .requestMatchers("/api/**").authenticated()

                        // Web pages (login screen etc.) stay open
                        .anyRequest().permitAll())
                .oauth2ResourceServer(o -> o.jwt(j -> j.jwtAuthenticationConverter(jwtAuthenticationConverter())));
        return http.build();
    }

    /** Reads the "roles" claim from our token and turns DISTRICT_OFFICER into ROLE_DISTRICT_OFFICER. */
    private JwtAuthenticationConverter jwtAuthenticationConverter() {
        JwtGrantedAuthoritiesConverter roles = new JwtGrantedAuthoritiesConverter();
        roles.setAuthoritiesClaimName("roles");
        roles.setAuthorityPrefix("ROLE_");
        JwtAuthenticationConverter converter = new JwtAuthenticationConverter();
        converter.setJwtGrantedAuthoritiesConverter(roles);
        return converter;
    }
}