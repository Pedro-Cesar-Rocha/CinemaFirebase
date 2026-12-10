package com.ifgoiano.cinemafirebase.controller;

import com.ifgoiano.cinemafirebase.dto.request.AvaliacaoRequest;
import com.ifgoiano.cinemafirebase.model.Avaliacao;
import com.ifgoiano.cinemafirebase.security.Usuario;
import com.ifgoiano.cinemafirebase.service.AvaliacaoService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequiredArgsConstructor
public class AvaliacaoController {

    private final AvaliacaoService service;

    @GetMapping("/api/filmes/{filmeId}/avaliacoes")
    List<Avaliacao> listar(@PathVariable String filmeId) {
        return service.doFilme(filmeId);
    }

    @GetMapping("/api/avaliacoes/minhas")
    List<Avaliacao> minhas(@AuthenticationPrincipal Usuario usuario) {
        return service.doCliente(usuario.uid());
    }

    @PutMapping("/api/filmes/{filmeId}/avaliacoes/minha")
    Avaliacao avaliar(@PathVariable String filmeId, @Valid @RequestBody AvaliacaoRequest dados,
            @AuthenticationPrincipal Usuario usuario) {
        return service.avaliar(filmeId, dados, usuario);
    }

    @DeleteMapping("/api/filmes/{filmeId}/avaliacoes/minha")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void excluirMinha(@PathVariable String filmeId, @AuthenticationPrincipal Usuario usuario) {
        service.excluir(filmeId, usuario.uid());
    }

    @DeleteMapping("/api/filmes/{filmeId}/avaliacoes/{uid}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PreAuthorize("hasRole('ADMIN')")
    void moderar(@PathVariable String filmeId, @PathVariable String uid) {
        service.excluir(filmeId, uid);
    }
}
