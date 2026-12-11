package com.ifgoiano.cinemafirebase.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties("cinema.firebase")
public record FirebaseProperties(String projectId, String storageBucket, String credenciais,
        boolean credenciaisFicticias) {
}
