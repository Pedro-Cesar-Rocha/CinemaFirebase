package com.ifgoiano.cinemafirebase.controller;

import com.ifgoiano.cinemafirebase.dto.request.ReservaRequest;
import com.ifgoiano.cinemafirebase.dto.request.SessaoRequest;
import com.ifgoiano.cinemafirebase.dto.response.MapaAssentosResponse;
import com.ifgoiano.cinemafirebase.dto.response.OcupacaoResponse;
import com.ifgoiano.cinemafirebase.dto.response.ReservaResponse;
import com.ifgoiano.cinemafirebase.model.Sessao;
import com.ifgoiano.cinemafirebase.security.Usuario;
import com.ifgoiano.cinemafirebase.service.AssentoService;
import com.ifgoiano.cinemafirebase.service.SessaoService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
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
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api/sessoes")
@RequiredArgsConstructor
public class SessaoController {

    private final SessaoService service;
    private final AssentoService assentos;

    @GetMapping
    List<Sessao> listar(@RequestParam(required = false) String filmeId,
            @RequestParam(required = false) String salaId,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate data) {
        return service.listar(filmeId, salaId, data);
    }

    @GetMapping("/{id}")
    Sessao buscar(@PathVariable String id) {
        return service.buscar(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasRole('ADMIN')")
    Sessao criar(@Valid @RequestBody SessaoRequest dados) {
        return service.criar(dados);
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    Sessao atualizar(@PathVariable String id, @Valid @RequestBody SessaoRequest dados) {
        return service.atualizar(id, dados);
    }

    @PostMapping("/{id}/cancelar")
    @PreAuthorize("hasRole('ADMIN')")
    Sessao cancelar(@PathVariable String id) {
        return service.cancelar(id);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PreAuthorize("hasRole('ADMIN')")
    void excluir(@PathVariable String id) {
        service.excluir(id);
    }

    @GetMapping("/{id}/assentos")
    MapaAssentosResponse mapa(@PathVariable String id) {
        return assentos.mapa(id);
    }

    /** Server-Sent Events alimentado por um listener em tempo real do Firestore. */
    @GetMapping(value = "/{id}/assentos/tempo-real", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    SseEmitter tempoReal(@PathVariable String id) {
        return assentos.acompanhar(id);
    }

    @GetMapping("/{id}/ocupacao")
    OcupacaoResponse ocupacao(@PathVariable String id) {
        return assentos.ocupacao(id);
    }

    @PostMapping("/{id}/reservas")
    @ResponseStatus(HttpStatus.CREATED)
    ReservaResponse reservar(@PathVariable String id, @Valid @RequestBody ReservaRequest pedido,
            @AuthenticationPrincipal Usuario usuario) {
        return assentos.reservar(id, pedido.assentos(), usuario);
    }

    @DeleteMapping("/{id}/reservas")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void liberar(@PathVariable String id, @AuthenticationPrincipal Usuario usuario) {
        assentos.liberar(id, usuario);
    }
}
