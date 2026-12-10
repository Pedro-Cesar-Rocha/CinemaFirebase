package com.ifgoiano.cinemafirebase.ingresso;

import com.ifgoiano.cinemafirebase.seguranca.Usuario;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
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
public class IngressoController {

    public record Item(@NotBlank String assento, @NotNull Ingresso.Tipo tipo, String documentoMeia) {
    }

    /** clienteId so e considerado quando a venda e feita por um atendente ou administrador. */
    public record Compra(@NotBlank String sessaoId, @NotEmpty List<@Valid Item> itens, String cupom,
            String clienteId) {
    }

    public record NovoAssento(@NotBlank String assento) {
    }

    public record Validacao(@NotBlank String codigo) {
    }

    private final IngressoService service;

    public IngressoController(IngressoService service) {
        this.service = service;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    List<Ingresso> comprar(@Valid @RequestBody Compra compra, @AuthenticationPrincipal Usuario usuario) {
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
    Ingresso trocarAssento(@PathVariable String id, @Valid @RequestBody NovoAssento novo,
            @AuthenticationPrincipal Usuario usuario) {
        return service.trocarAssento(id, novo.assento(), usuario);
    }

    @PostMapping("/{id}/cancelar")
    Ingresso cancelar(@PathVariable String id, @AuthenticationPrincipal Usuario usuario) {
        return service.cancelar(id, usuario);
    }

    @PostMapping("/validar")
    @PreAuthorize("hasAnyRole('ADMIN','ATENDENTE')")
    Ingresso validar(@Valid @RequestBody Validacao validacao) {
        return service.validar(validacao.codigo());
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PreAuthorize("hasRole('ADMIN')")
    void excluir(@PathVariable String id) {
        service.excluir(id);
    }
}
