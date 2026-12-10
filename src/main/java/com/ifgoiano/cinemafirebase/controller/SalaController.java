package com.ifgoiano.cinemafirebase.controller;

import com.ifgoiano.cinemafirebase.dto.request.SalaRequest;
import com.ifgoiano.cinemafirebase.model.Sala;
import com.ifgoiano.cinemafirebase.service.SalaService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/salas")
@RequiredArgsConstructor
public class SalaController {

    private final SalaService service;

    @GetMapping
    List<Sala> listar() {
        return service.listar();
    }

    @GetMapping("/{id}")
    Sala buscar(@PathVariable String id) {
        return service.buscar(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasRole('ADMIN')")
    Sala criar(@Valid @RequestBody SalaRequest dados) {
        return service.criar(dados);
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    Sala atualizar(@PathVariable String id, @Valid @RequestBody SalaRequest dados) {
        return service.atualizar(id, dados);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PreAuthorize("hasRole('ADMIN')")
    void excluir(@PathVariable String id) {
        service.excluir(id);
    }
}
