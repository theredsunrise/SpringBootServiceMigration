package com.example.servicea;


import org.springframework.boot.context.properties.ConfigurationPropertiesScan;
import org.springframework.cache.annotation.EnableCaching;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;

@Configuration
@EnableCaching
@EnableScheduling
@EnableMethodSecurity
@ConfigurationPropertiesScan
public class AppConfig {
}
