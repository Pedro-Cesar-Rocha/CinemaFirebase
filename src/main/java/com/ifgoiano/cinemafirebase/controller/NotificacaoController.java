package com.ifgoiano.cinemafirebase.controller;

import com.ifgoiano.cinemafirebase.dto.request.CampanhaRequest;
import com.ifgoiano.cinemafirebase.dto.request.DispositivoRequest;
import com.ifgoiano.cinemafirebase.model.Notificacao;
import com.ifgoiano.cinemafirebase.security.Usuario;
import com.ifgoiano.cinemafirebase.service.NotificacaoService;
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
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/notificacoes")
@RequiredArgsConstructor
public class NotificacaoController {

    private final NotificacaoService service;

    @GetMapping
    List<Notificacao> listar(@AuthenticationPrincipal Usuario usuario) {
        return service.listar(usuario.uid());
    }

    @PutMapping("/{id}/lida")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void marcarLida(@PathVariable String id, @AuthenticationPrincipal Usuario usuario) {
        service.marcarLida(usuario.uid(), id);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void excluir(@PathVariable String id, @AuthenticationPrincipal Usuario usuario) {
        service.excluir(usuario.uid(), id);
    }

    @PostMapping("/dispositivos")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void registrar(@Valid @RequestBody DispositivoRequest d, @AuthenticationPrincipal Usuario usuario)
            throws Exception {
        service.registrarDispositivo(usuario.uid(), d.token());
    }

    @DeleteMapping("/dispositivos")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void remover(@Valid @RequestBody DispositivoRequest d, @AuthenticationPrincipal Usuario usuario)
            throws Exception {
        service.removerDispositivo(usuario.uid(), d.token());
    }

    @PostMapping("/campanhas")
    @PreAuthorize("hasRole('ADMIN')")
    Map<String, String> campanha(@Valid @RequestBody CampanhaRequest c) throws Exception {
        return Map.of("messageId", service.campanha(c.titulo(), c.corpo()));
    }
}
