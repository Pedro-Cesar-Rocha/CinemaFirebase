package com.ifgoiano.cinemafirebase.filme;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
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
public class FilmeController {

    public record Dados(
            @NotBlank @Size(max = 150) String titulo,
            @NotBlank @Size(max = 2000) String sinopse,
            @NotBlank String diretor,
            @Min(1) @Max(400) int duracaoMin,
            @NotNull Classificacao classificacao,
            @NotEmpty List<@NotBlank String> generos,
            @NotNull Filme.Status status) {
    }

    private final FilmeService service;

    public FilmeController(FilmeService service) {
        this.service = service;
    }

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
    Filme criar(@Valid @RequestBody Dados dados) {
        return service.criar(dados);
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    Filme atualizar(@PathVariable String id, @Valid @RequestBody Dados dados) {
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
