package com.example.servicea.auth.infrastructure.adapter.out.auth;

import com.example.servicea.auth.domain.Role;
import com.example.servicea.auth.infrastructure.adapter.out.auth.model.JwtAuthAppProperties;
import io.swagger.v3.oas.annotations.OpenAPIDefinition;
import io.swagger.v3.oas.annotations.enums.SecuritySchemeType;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.security.SecurityScheme;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Primary;
import org.springframework.http.HttpMethod;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.authentication.configuration.AuthenticationConfiguration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.factory.PasswordEncoderFactories;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.core.DelegatingOAuth2TokenValidator;
import org.springframework.security.oauth2.core.OAuth2TokenValidator;
import org.springframework.security.oauth2.jwt.*;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
import org.springframework.security.oauth2.server.resource.authentication.JwtGrantedAuthoritiesConverter;
import org.springframework.security.oauth2.server.resource.web.BearerTokenAuthenticationEntryPoint;
import org.springframework.security.oauth2.server.resource.web.access.BearerTokenAccessDeniedHandler;
import org.springframework.security.web.SecurityFilterChain;

import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;

@Configuration(proxyBeanMethods = false)
@OpenAPIDefinition(security = @SecurityRequirement(name = "bearerAuth"))
@SecurityScheme(name = "bearerAuth", type = SecuritySchemeType.HTTP, scheme = "bearer", bearerFormat = "JWT")
public class SecurityConfig {

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http, JwtAuthenticationConverter jwtAuthenticationConverter) {
        return http
                .cors(Customizer.withDefaults())
                .csrf(AbstractHttpConfigurer::disable)
                .formLogin(AbstractHttpConfigurer::disable)
                .sessionManagement(session ->
                        session.sessionCreationPolicy(SessionCreationPolicy.STATELESS)
                )
                .authorizeHttpRequests(authorizeRequests ->
                        authorizeRequests
                                .requestMatchers("/swagger-ui/**", "/v3/api-docs/**", "/v3/api-docs.yaml").permitAll()
                                .requestMatchers(HttpMethod.POST, "/api/*/users", "/api/*/users/login", "/api/*/users/refresh").permitAll()
                                .requestMatchers(HttpMethod.DELETE, "/api/*/users/{id}").hasRole(Role.ADMIN.name())
                                .anyRequest().authenticated()
                )
                .oauth2ResourceServer(
                        oauth2 ->
                                oauth2.jwt(jwt -> jwt.jwtAuthenticationConverter(jwtAuthenticationConverter))
                )
                .exceptionHandling(ex -> ex
                        .authenticationEntryPoint(new BearerTokenAuthenticationEntryPoint())
                        .accessDeniedHandler(new BearerTokenAccessDeniedHandler())
                )
                .build();
    }

    @Bean
    public JwtAuthenticationConverter jwtAuthenticationConverter() {
        var grantedConverter = new JwtGrantedAuthoritiesConverter();
        grantedConverter.setAuthoritiesClaimName(JwtAuthAppProperties.CLAIM_ROLE);
        grantedConverter.setAuthorityPrefix("ROLE_");
        var converter = new JwtAuthenticationConverter();
        converter.setJwtGrantedAuthoritiesConverter(grantedConverter);
        return converter;
    }

    @Bean
    JwtEncoder jwtEncoder(JwtAuthAppProperties properties) {
        var keySpec = new SecretKeySpec(properties.secret().getBytes(StandardCharsets.UTF_8),
                JwtAuthAppProperties.SECRET_KEY_JWS_ALGORITHM);
        return NimbusJwtEncoder.withSecretKey(keySpec).algorithm(
                JwtAuthAppProperties.JWS_ALGORITHM
        ).build();
    }

    @Bean
    @Primary
    JwtDecoder jwtDecoder(JwtAuthAppProperties properties) {
        var keySpec = new SecretKeySpec(properties.secret().getBytes(StandardCharsets.UTF_8),
                JwtAuthAppProperties.SECRET_KEY_JWS_ALGORITHM);
        var decoder = NimbusJwtDecoder.withSecretKey(keySpec)
                .macAlgorithm(JwtAuthAppProperties.JWS_ALGORITHM)
                .build();
        OAuth2TokenValidator<Jwt> defaultValidator = JwtValidators.createDefaultWithIssuer(properties.issuer());
        decoder.setJwtValidator(new DelegatingOAuth2TokenValidator<>(defaultValidator,
                new JwtClaimValidator<>(
                        JwtAuthAppProperties.CLAIM_TOKEN_TYPE,
                        JwtAuthAppProperties.TOKEN_TYPE_ACCESS::equals)));
        return decoder;
    }

    @Bean("refreshDecoder")
    JwtDecoder refreshDecoder(JwtAuthAppProperties properties) {
        var keySpec = new SecretKeySpec(
                properties.secret().getBytes(StandardCharsets.UTF_8),
                JwtAuthAppProperties.SECRET_KEY_JWS_ALGORITHM);
        var decoder = NimbusJwtDecoder.withSecretKey(keySpec)
                .macAlgorithm(JwtAuthAppProperties.JWS_ALGORITHM)
                .build();
        OAuth2TokenValidator<Jwt> defaultValidator = JwtValidators.createDefaultWithIssuer(properties.issuer());
        decoder.setJwtValidator(new DelegatingOAuth2TokenValidator<>(defaultValidator,
                new JwtClaimValidator<>(
                        JwtAuthAppProperties.CLAIM_TOKEN_TYPE,
                        JwtAuthAppProperties.TOKEN_TYPE_REFRESH::equals)));
        return decoder;
    }

    @Bean
    public PasswordEncoder passwordEncoder() {
        return PasswordEncoderFactories.createDelegatingPasswordEncoder();
    }

}
