package com.ifgoiano.cinemafirebase.controller;

import com.ifgoiano.cinemafirebase.model.Compra;
import com.ifgoiano.cinemafirebase.model.Ingresso;
import com.ifgoiano.cinemafirebase.service.IngressoService;
import com.google.firebase.auth.FirebaseAuthException;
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

import java.security.Principal;
import java.util.List;

@RestController
@RequestMapping("/api/ingressos")
@RequiredArgsConstructor
public class IngressoController {

    private final IngressoService service;

    @GetMapping
    List<Ingresso> listar() {
        return service.listar();
    }

    @GetMapping("/{id}")
    Ingresso buscar(@PathVariable String id) {
        return service.buscar(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    Ingresso criar(@Valid @RequestBody Ingresso dados) {
        return service.criar(dados);
    }

    @PutMapping("/{id}")
    Ingresso atualizar(@PathVariable String id, @Valid @RequestBody Ingresso dados) {
        return service.atualizar(id, dados);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void excluir(@PathVariable String id) {
        service.excluir(id);
    }

    // As duas rotas abaixo valem para qualquer usuario logado (ver SecurityConfig)

    @GetMapping("/meus")
    List<Ingresso> meus(Principal logado) {
        return service.listarDoCliente(logado.getName());
    }

    @PostMapping("/comprar")
    @ResponseStatus(HttpStatus.CREATED)
    Ingresso comprar(@Valid @RequestBody Compra compra, Principal logado) throws FirebaseAuthException {
        return service.comprar(logado.getName(), compra);
    }
}
