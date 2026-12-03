package com.example.servicea.support;

import com.example.servicea.auth.infrastructure.adapter.out.auth.model.JwtAuthAppProperties;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;

@TestConfiguration(proxyBeanMethods = false)
@EnableConfigurationProperties(JwtAuthAppProperties.class)
@EnableMethodSecurity
@EnableWebSecurity
public class JwtPropertiesConfiguration {
}
