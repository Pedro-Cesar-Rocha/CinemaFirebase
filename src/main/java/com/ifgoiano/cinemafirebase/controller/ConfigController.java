package com.ifgoiano.cinemafirebase.controller;

import com.ifgoiano.cinemafirebase.model.RegrasCinema;
import com.ifgoiano.cinemafirebase.service.RemoteConfigService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
public class ConfigController {

    private final RemoteConfigService config;

    /** Regras de negocio em vigor (Remote Config). */
    @GetMapping("/api/config")
    RegrasCinema regras() {
        return config.regras();
    }
}
