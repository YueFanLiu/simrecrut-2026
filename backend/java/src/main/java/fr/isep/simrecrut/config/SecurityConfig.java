package fr.isep.simrecrut.config;

import fr.isep.simrecrut.security.authentication.AuthenticationErrorHandler;
import fr.isep.simrecrut.security.authentication.JwtSessionAuthenticationConverter;
import org.springframework.boot.actuate.autoconfigure.security.servlet.EndpointRequest;
import org.springframework.boot.actuate.health.HealthEndpoint;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

import java.time.Duration;
import java.util.Arrays;
import java.util.List;

@Profile("!resume-workspace")
@EnableMethodSecurity
@Configuration(proxyBeanMethods = false)
public class SecurityConfig {

    /**
     * Cross-origin access for a frontend hosted on another domain (e.g. Cloudflare Pages).
     * Empty by default, so same-origin deployments behind a /prod-api proxy are unchanged.
     * Authentication uses a Bearer header, so credentials (cookies) are not allowed.
     */
    @Bean
    CorsConfigurationSource corsConfigurationSource(
        @Value("${simrecrut.cors.allowed-origins:}") String allowedOrigins) {

        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        List<String> origins = Arrays.stream(allowedOrigins.split(","))
            .map(String::trim)
            .filter(origin -> !origin.isEmpty())
            .toList();
        if (origins.isEmpty()) {
            return source;
        }
        CorsConfiguration cors = new CorsConfiguration();
        cors.setAllowedOrigins(origins);
        cors.setAllowedMethods(List.of("GET", "POST", "PUT", "PATCH", "DELETE", "OPTIONS"));
        cors.setAllowedHeaders(List.of("Authorization", "Content-Type", "Accept", "Accept-Language"));
        cors.setExposedHeaders(List.of("Content-Disposition"));
        cors.setAllowCredentials(false);
        cors.setMaxAge(Duration.ofHours(1));
        source.registerCorsConfiguration("/**", cors);
        return source;
    }

    @Bean
    SecurityFilterChain securityFilterChain(
        HttpSecurity http,
        JwtSessionAuthenticationConverter converter,
        AuthenticationErrorHandler errors) throws Exception {

        http
            .cors(Customizer.withDefaults())
            .csrf(csrf -> csrf.ignoringRequestMatchers(
                "/api/v1/auth/registration/code",
                "/api/v1/auth/register",
                "/api/v1/auth/login",
                "/api/v1/auth/logout",
                "/api/v1/auth/password-reset",
                "/api/v1/auth/password-reset/code",
                "/api/v1/admin/users",
                "/api/v1/admin/users/**",
                "/api/v1/admin/roles/**",
                "/api/v1/hr/jobs",
                "/api/v1/hr/jobs/**",
                "/api/v1/resumes",
                "/api/v1/candidate/cases",
                "/api/v1/candidate/cases/**",
                "/api/v1/reviewer/tasks/**",
                "/api/v1/research/cases/**",
                "/api/v1/resumes/**"))
            .sessionManagement(session -> session
                .sessionCreationPolicy(
                    SessionCreationPolicy.STATELESS))
            .requestCache(cache -> cache.disable())
            .logout(logout -> logout.disable())
            .authorizeHttpRequests(authorize -> authorize
                .requestMatchers(HttpMethod.GET,
                    "/swagger-ui.html", "/swagger-ui/**",
                    "/v3/api-docs", "/v3/api-docs.yaml", "/v3/api-docs/**", "/v3/api-docs.yaml/**")
                .permitAll()
                .requestMatchers(
                    EndpointRequest.to(HealthEndpoint.class))
                .permitAll()
                .requestMatchers(
                    HttpMethod.POST,
                    "/api/v1/auth/registration/code",
                    "/api/v1/auth/register",
                    "/api/v1/auth/login")
                .permitAll()
                .requestMatchers(HttpMethod.POST, "/api/v1/auth/password-reset", "/api/v1/auth/password-reset/code")
                .permitAll()
                .requestMatchers(HttpMethod.GET, "/api/v1/auth/password-reset/options")
                .permitAll()
                .requestMatchers(
                    HttpMethod.GET,
                    "/api/v1/auth/me")
                .authenticated()
                .requestMatchers(
                    HttpMethod.POST,
                    "/api/v1/auth/logout")
                .authenticated()
                .requestMatchers("/api/v1/resumes/**")
                .authenticated()
                .requestMatchers("/api/v1/candidate/cases", "/api/v1/candidate/cases/**")
                .hasRole("CANDIDATE")
                .requestMatchers("/api/v1/hr/jobs", "/api/v1/hr/jobs/**")
                .hasRole("HR")
                .requestMatchers("/api/v1/hr/cases", "/api/v1/hr/cases/**")
                .hasRole("HR")
                .requestMatchers("/api/v1/reviewer/tasks", "/api/v1/reviewer/tasks/**")
                .hasAnyRole("HR", "RESEARCHER")
                .requestMatchers("/api/v1/research/cases/**")
                .hasRole("RESEARCHER")
                // Published jobs are public: visitors may browse them before signing in.
                .requestMatchers(HttpMethod.GET, "/api/v1/candidate/jobs", "/api/v1/candidate/jobs/**")
                .permitAll()
                .requestMatchers("/api/v1/admin/users", "/api/v1/admin/users/**",
                    "/api/v1/admin/roles", "/api/v1/admin/roles/**", "/api/v1/admin/permissions")
                .hasRole("ADMIN")
                .anyRequest()
                .denyAll())
            .exceptionHandling(exception -> exception
                .authenticationEntryPoint(errors)
                .accessDeniedHandler(errors))
            .oauth2ResourceServer(resource -> resource
                .jwt(jwt -> jwt
                    .jwtAuthenticationConverter(converter))
                .authenticationEntryPoint(errors)
                .accessDeniedHandler(errors));

        return http.build();
    }
}
