package com.ifgoiano.cinemafirebase.controller;

import com.ifgoiano.cinemafirebase.dto.request.CompraRequest;
import com.ifgoiano.cinemafirebase.dto.request.TrocaAssentoRequest;
import com.ifgoiano.cinemafirebase.dto.request.ValidacaoRequest;
import com.ifgoiano.cinemafirebase.model.Ingresso;
import com.ifgoiano.cinemafirebase.security.Usuario;
import com.ifgoiano.cinemafirebase.service.IngressoService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/ingressos")
@RequiredArgsConstructor
public class IngressoController {

    private final IngressoService service;

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    List<Ingresso> comprar(@Valid @RequestBody CompraRequest compra, @AuthenticationPrincipal Usuario usuario) {
        return service.comprar(compra, usuario);
    }

    @GetMapping
    List<Ingresso> listar(@RequestParam(required = false) String sessaoId,
            @RequestParam(required = false) String clienteId, @AuthenticationPrincipal Usuario usuario) {
        return service.listar(sessaoId, clienteId, usuario);
    }

    @GetMapping("/{id}")
    Ingresso buscar(@PathVariable String id, @AuthenticationPrincipal Usuario usuario) {
        return service.buscar(id, usuario);
    }

    @PutMapping("/{id}/assento")
    Ingresso trocarAssento(@PathVariable String id, @Valid @RequestBody TrocaAssentoRequest novo,
            @AuthenticationPrincipal Usuario usuario) {
        return service.trocarAssento(id, novo.assento(), usuario);
    }

    @PostMapping("/{id}/cancelar")
    Ingresso cancelar(@PathVariable String id, @AuthenticationPrincipal Usuario usuario) {
        return service.cancelar(id, usuario);
    }

    @PostMapping("/validar")
    @PreAuthorize("hasAnyRole('ADMIN','ATENDENTE')")
    Ingresso validar(@Valid @RequestBody ValidacaoRequest validacao) {
        return service.validar(validacao.codigo());
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PreAuthorize("hasRole('ADMIN')")
    void excluir(@PathVariable String id) {
        service.excluir(id);
    }
}
