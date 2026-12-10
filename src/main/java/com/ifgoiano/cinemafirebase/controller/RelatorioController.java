package com.ifgoiano.cinemafirebase.controller;

import com.ifgoiano.cinemafirebase.dto.response.ResumoResponse;
import com.ifgoiano.cinemafirebase.service.RelatorioService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/relatorios")
@PreAuthorize("hasRole('ADMIN')")
@RequiredArgsConstructor
public class RelatorioController {

    private final RelatorioService service;

    @GetMapping("/resumo")
    ResumoResponse resumo() {
        return service.resumo();
    }

    @GetMapping("/auditoria")
    List<Map<String, Object>> auditoria() {
        return service.auditoria();
    }
}
