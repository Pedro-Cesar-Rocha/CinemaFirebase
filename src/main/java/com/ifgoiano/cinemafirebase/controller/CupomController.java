package com.ifgoiano.cinemafirebase.controller;

import com.ifgoiano.cinemafirebase.dto.request.CupomAlteracaoRequest;
import com.ifgoiano.cinemafirebase.dto.request.CupomRequest;
import com.ifgoiano.cinemafirebase.model.Cupom;
import com.ifgoiano.cinemafirebase.service.CupomService;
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
@RequestMapping("/api/cupons")
@PreAuthorize("hasRole('ADMIN')")
@RequiredArgsConstructor
public class CupomController {

    private final CupomService service;

    @GetMapping
    List<Cupom> listar() {
        return service.listar();
    }

    @GetMapping("/{codigo}")
    Cupom buscar(@PathVariable String codigo) {
        return service.buscar(codigo);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    Cupom criar(@Valid @RequestBody CupomRequest novo) {
        return service.criar(novo);
    }

    @PutMapping("/{codigo}")
    Cupom atualizar(@PathVariable String codigo, @Valid @RequestBody CupomAlteracaoRequest alteracao) {
        return service.atualizar(codigo, alteracao);
    }

    @DeleteMapping("/{codigo}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void excluir(@PathVariable String codigo) {
        service.excluir(codigo);
    }
}
