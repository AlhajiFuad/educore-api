package com.educore.educore_api.config;

import java.util.ArrayList;
import java.util.Collection;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.authentication.AbstractAuthenticationToken;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
import org.springframework.security.oauth2.server.resource.authentication.JwtGrantedAuthoritiesConverter;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.core.convert.converter.Converter;

@Configuration
@EnableWebSecurity
public class SecurityConfig {

        @Bean
        public PasswordEncoder passwordEncoder() {
                return new BCryptPasswordEncoder();
        }

        @Bean
        public Converter<Jwt, ? extends AbstractAuthenticationToken> jwtAuthenticationConverter() {

                JwtGrantedAuthoritiesConverter scopeConverter = new JwtGrantedAuthoritiesConverter();

                JwtAuthenticationConverter converter = new JwtAuthenticationConverter();

                converter.setJwtGrantedAuthoritiesConverter(jwt -> {
                        Collection<GrantedAuthority> authorities = new ArrayList<>(scopeConverter.convert(jwt));

                        String platformRole = jwt.getClaimAsString("platformRole");

                        if ("PLATFORM_ADMIN".equals(platformRole)) {
                                authorities.add(
                                                new SimpleGrantedAuthority("ROLE_PLATFORM_ADMIN"));
                        }

                        return authorities;
                });

                return converter;
        }

        @Bean
        public SecurityFilterChain securityFilterChain(
                        HttpSecurity http,
                        Converter<Jwt, ? extends AbstractAuthenticationToken> jwtAuthenticationConverter)
                        throws Exception {

                http
                                .csrf(AbstractHttpConfigurer::disable)
                                .formLogin(AbstractHttpConfigurer::disable)
                                .httpBasic(AbstractHttpConfigurer::disable)

                                .sessionManagement(session -> session
                                                .sessionCreationPolicy(SessionCreationPolicy.STATELESS))

                                .authorizeHttpRequests(auth -> auth
                                                .requestMatchers(
                                                                "/api/auth/**",
                                                                "/swagger-ui.html",
                                                                "/swagger-ui/**",
                                                                "/v3/api-docs/**")
                                                .permitAll()

                                                .requestMatchers(
                                                                HttpMethod.POST,
                                                                "/api/onboarding/applications")
                                                .permitAll()

                                                .requestMatchers(
                                                                "/api/schools/*/memberships",
                                                                "/api/schools/*/memberships/**")
                                                .authenticated()
                                                .requestMatchers("/api/schools/*/academic-years",
                                                                "/api/schools/*/academic-years/**",
                                                                "/api/schools/*/classes",
                                                                "/api/schools/*/classes/**")
                                                .authenticated()
                                                .requestMatchers(
                                                                "/api/schools/*/teachers",
                                                                "/api/schools/*/teachers/**",
                                                                "/api/schools/*/students",
                                                                "/api/schools/*/students/**")
                                                .authenticated()
                                                .requestMatchers(
                                                                "/api/schools/*/subjects",
                                                                "/api/schools/*/subjects/**")
                                                .authenticated()
                                                .requestMatchers(
                                                                "/api/schools/*/classes/*/timetable",
                                                                "/api/schools/*/classes/*/timetable/**")
                                                .authenticated()
                                                .requestMatchers(
                                                                "/api/schools/*/classes/*/attendance",
                                                                "/api/schools/*/classes/*/attendance/**")
                                                .authenticated()

                                                .requestMatchers(
                                                                "/api/schools/*/classes/*/assessments",
                                                                "/api/schools/*/classes/*/assessments/**",
                                                                "/api/schools/*/grading-bands",
                                                                "/api/schools/*/grading-bands/**")
                                                .authenticated()
                                                .requestMatchers(
                                                                "/api/schools/*/fee-structures",
                                                                "/api/schools/*/fee-structures/**")
                                                .authenticated()
                                                .requestMatchers(
                                                                "/api/schools/*/fee-assignments",
                                                                "/api/schools/*/fee-assignments/**")
                                                .authenticated()
                                                .requestMatchers(
                                                                "/api/schools/*/payments",
                                                                "/api/schools/*/payments/**")
                                                .authenticated()
                                                .requestMatchers(
                                                                "/api/schools/*/financial-reports",
                                                                "/api/schools/*/financial-reports/**")
                                                .authenticated()
                                                .requestMatchers(
                                                                "/api/schools/*/calendar",
                                                                "/api/schools/*/calendar/**",
                                                                "/api/schools/*/announcements",
                                                                "/api/schools/*/announcements/**")
                                                .authenticated()
                                                .requestMatchers(
                                                                "/api/schools/*/students/*/guardians",
                                                                "/api/schools/*/students/*/guardians/**",
                                                                "/api/schools/*/parent/**")
                                                .authenticated()
                                                .requestMatchers(
                                                                "/api/schools/*/students/*/guardians",
                                                                "/api/schools/*/students/*/guardians/**",
                                                                "/api/schools/*/parent",
                                                                "/api/schools/*/parent/**")
                                                .authenticated()
                                                .requestMatchers(
                                                                "/api/schools/*/notifications",
                                                                "/api/schools/*/notifications/**")
                                                .authenticated()
                                                .requestMatchers(
                                                                "/api/schools/*/classes/*/report-cards",
                                                                "/api/schools/*/classes/*/report-cards/**")
                                                .authenticated()
                                                .requestMatchers(
                                                                "/api/schools/*/student/progress")
                                                .authenticated()
                                                .requestMatchers(
                                                                "/api/schools/*/analytics",
                                                                "/api/schools/*/analytics/**")
                                                .authenticated()
                                                .requestMatchers(
                                                                "/api/onboarding/applications/**",
                                                                "/api/schools/**")
                                                .hasRole("PLATFORM_ADMIN")

                                                .anyRequest().authenticated())

                                .oauth2ResourceServer(oauth2 -> oauth2
                                                .jwt(jwt -> jwt
                                                                .jwtAuthenticationConverter(
                                                                                jwtAuthenticationConverter)));

                return http.build();
        }
}