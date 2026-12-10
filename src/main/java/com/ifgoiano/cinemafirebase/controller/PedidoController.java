package com.ifgoiano.cinemafirebase.controller;

import com.ifgoiano.cinemafirebase.dto.request.PedidoRequest;
import com.ifgoiano.cinemafirebase.model.Pedido;
import com.ifgoiano.cinemafirebase.security.Usuario;
import com.ifgoiano.cinemafirebase.service.PedidoService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/pedidos")
@RequiredArgsConstructor
public class PedidoController {

    private final PedidoService service;

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    Pedido criar(@Valid @RequestBody PedidoRequest novo, @AuthenticationPrincipal Usuario usuario) {
        return service.criar(novo, usuario);
    }

    @GetMapping
    List<Pedido> listar(@AuthenticationPrincipal Usuario usuario) {
        return service.listar(usuario);
    }

    @GetMapping("/{id}")
    Pedido buscar(@PathVariable String id, @AuthenticationPrincipal Usuario usuario) {
        return service.buscar(id, usuario);
    }

    @PostMapping("/{id}/entregar")
    @PreAuthorize("hasAnyRole('ADMIN','ATENDENTE')")
    Pedido entregar(@PathVariable String id, @AuthenticationPrincipal Usuario usuario) {
        return service.entregar(id, usuario);
    }

    @PostMapping("/{id}/cancelar")
    Pedido cancelar(@PathVariable String id, @AuthenticationPrincipal Usuario usuario) {
        return service.cancelar(id, usuario);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PreAuthorize("hasRole('ADMIN')")
    void excluir(@PathVariable String id) {
        service.excluir(id);
    }
}
