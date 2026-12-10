package com.ifgoiano.cinemafirebase.controller;

import com.ifgoiano.cinemafirebase.dto.request.FilmeRequest;
import com.ifgoiano.cinemafirebase.model.Filme;
import com.ifgoiano.cinemafirebase.service.FilmeService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.access.prepost.PreAuthorize;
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
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.List;

@RestController
@RequestMapping("/api/filmes")
@RequiredArgsConstructor
public class FilmeController {

    private final FilmeService service;

    @GetMapping
    List<Filme> listar(@RequestParam(required = false) Filme.Status status,
            @RequestParam(required = false) String genero,
            @RequestParam(required = false) String apos,
            @RequestParam(defaultValue = "20") int limite) {
        return service.listar(status, genero, apos, limite);
    }

    @GetMapping("/{id}")
    Filme buscar(@PathVariable String id) {
        return service.buscar(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasRole('ADMIN')")
    Filme criar(@Valid @RequestBody FilmeRequest dados) {
        return service.criar(dados);
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    Filme atualizar(@PathVariable String id, @Valid @RequestBody FilmeRequest dados) {
        return service.atualizar(id, dados);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PreAuthorize("hasRole('ADMIN')")
    void excluir(@PathVariable String id) {
        service.excluir(id);
    }

    @PostMapping(value = "/{id}/poster", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @PreAuthorize("hasRole('ADMIN')")
    Filme poster(@PathVariable String id, @RequestParam("arquivo") MultipartFile arquivo) throws IOException {
        return service.salvarPoster(id, arquivo);
    }
}
