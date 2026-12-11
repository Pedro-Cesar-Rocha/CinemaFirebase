package com.ifgoiano.cinemafirebase.controller;

import com.ifgoiano.cinemafirebase.model.Sessao;
import com.ifgoiano.cinemafirebase.service.SessaoService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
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
@RequestMapping("/api/sessoes")
@RequiredArgsConstructor
public class SessaoController {

    private final SessaoService service;

    @GetMapping
    List<Sessao> listar() {
        return service.listar();
    }

    @GetMapping("/{id}")
    Sessao buscar(@PathVariable String id) {
        return service.buscar(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    Sessao criar(@Valid @RequestBody Sessao dados) {
        return service.criar(dados);
    }

    @PutMapping("/{id}")
    Sessao atualizar(@PathVariable String id, @Valid @RequestBody Sessao dados) {
        return service.atualizar(id, dados);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void excluir(@PathVariable String id) {
        service.excluir(id);
    }

    @GetMapping("/{id}/assentos-livres")
    List<String> assentosLivres(@PathVariable String id) {
        return service.assentosLivres(id);
    }
}
