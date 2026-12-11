package com.ifgoiano.cinemafirebase.controller;

import com.ifgoiano.cinemafirebase.model.Cliente;
import com.ifgoiano.cinemafirebase.service.ClienteService;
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
@RequestMapping("/api/clientes")
@RequiredArgsConstructor
public class ClienteController {

    private final ClienteService service;

    @GetMapping
    List<Cliente> listar() {
        return service.listar();
    }

    @GetMapping("/{id}")
    Cliente buscar(@PathVariable String id) {
        return service.buscar(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    Cliente criar(@Valid @RequestBody Cliente dados) {
        return service.criar(dados);
    }

    @PutMapping("/{id}")
    Cliente atualizar(@PathVariable String id, @Valid @RequestBody Cliente dados) {
        return service.atualizar(id, dados);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void excluir(@PathVariable String id) {
        service.excluir(id);
    }
}
