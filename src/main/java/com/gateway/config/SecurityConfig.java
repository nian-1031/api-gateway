package com.gateway.config;

import com.gateway.security.SessionAuthFilter;
import com.gateway.security.TokenAuthFilter;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

import java.util.List;

@Configuration
@EnableWebSecurity
public class SecurityConfig {

    private final SessionAuthFilter sessionAuthFilter;
    private final TokenAuthFilter tokenAuthFilter;

    public SecurityConfig(SessionAuthFilter sessionAuthFilter, TokenAuthFilter tokenAuthFilter) {
        this.sessionAuthFilter = sessionAuthFilter;
        this.tokenAuthFilter = tokenAuthFilter;
    }

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    public SecurityFilterChain filterChain(HttpSecurity http) throws Exception {
        http
            .cors(cors -> cors.configurationSource(corsConfigurationSource()))
            .csrf(csrf -> csrf.disable())
            .sessionManagement(sm -> sm
                .sessionCreationPolicy(SessionCreationPolicy.NEVER)
                .sessionFixation(sf -> sf.none()))
            .formLogin(fl -> fl.disable())
            .httpBasic(hb -> hb.disable())
            .exceptionHandling(eh -> eh
                .authenticationEntryPoint((req, resp, ex) ->
                    resp.sendError(HttpServletResponse.SC_UNAUTHORIZED, "Unauthorized"))
                .accessDeniedHandler((req, resp, ex) ->
                    resp.sendError(HttpServletResponse.SC_FORBIDDEN, "Forbidden"))
            )
            .authorizeHttpRequests(auth -> auth
                // Public endpoints
                .requestMatchers(
                    "/api/setup", "/api/status", "/api/captcha", "/api/notice",
                    "/api/models", "/api/model/list", "/api/pricing",
                    "/api/user/register", "/api/user/login", "/api/user/login/totp", "/api/user/logout",
                    "/api/user/self", "/api/user/check-username",
                    "/api/user/reset", "/api/reset_password",
                    "/api/verification", "/api/user/groups",
                    "/api/oauth/**",
                    "/api/admin/oauth/public",
                    "/api/stripe/webhook", "/api/creem/webhook",
                    "/api/waffo/webhook", "/api/waffo-pancake/webhook/**",
                    "/api/user/epay/notify",
                    "/api/subscription/plans", "/api/subscription/epay/**",
                    "/api/topup/pricing",
                    "/api/ratio_config", "/api/about",
                    "/api/user-agreement", "/api/privacy-policy",
                    "/api/home_page_content", "/api/uptime/status",
                    "/api/rankings", "/api/perf-metrics/**"
                ).permitAll()
                // Relay endpoints use API token auth (handled by TokenAuthFilter)
                .requestMatchers("/v1/**", "/mj/**", "/suno/**", "/pg/**").permitAll()
                // Everything under /api/ requires session auth
                .requestMatchers("/api/**").authenticated()
                .anyRequest().permitAll()
            )
            .addFilterBefore(sessionAuthFilter, UsernamePasswordAuthenticationFilter.class)
            .addFilterAfter(tokenAuthFilter, SessionAuthFilter.class);

        return http.build();
    }

    @Bean
    public CorsConfigurationSource corsConfigurationSource() {
        CorsConfiguration config = new CorsConfiguration();
        config.setAllowedOriginPatterns(List.of("*"));
        config.setAllowedMethods(List.of("GET", "POST", "PUT", "DELETE", "PATCH", "OPTIONS"));
        config.setAllowedHeaders(List.of("*"));
        config.setAllowCredentials(true);

        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/**", config);
        return source;
    }
}
