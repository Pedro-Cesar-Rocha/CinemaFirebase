package com.ifgoiano.cinemafirebase.sessao;

import com.ifgoiano.cinemafirebase.seguranca.Usuario;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Future;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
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

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api/sessoes")
public class SessaoController {

    public record Dados(
            @NotBlank String filmeId,
            @NotBlank String salaId,
            @NotNull @Future Instant inicio,
            @NotNull Sessao.Formato formato,
            @NotNull Sessao.Idioma idioma,
            @Min(100) long precoCentavos) {
    }

    public record PedidoReserva(@NotEmpty List<@NotBlank String> assentos) {
    }

    public record Reserva(String sessaoId, List<String> assentos, Instant expiraEm) {
    }

    private final SessaoService service;
    private final AssentoService assentos;

    public SessaoController(SessaoService service, AssentoService assentos) {
        this.service = service;
        this.assentos = assentos;
    }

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
    Sessao criar(@Valid @RequestBody Dados dados) {
        return service.criar(dados);
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    Sessao atualizar(@PathVariable String id, @Valid @RequestBody Dados dados) {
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
    AssentoService.Mapa mapa(@PathVariable String id) {
        return assentos.mapa(id);
    }

    /** Server-Sent Events alimentado por um listener em tempo real do Firestore. */
    @GetMapping(value = "/{id}/assentos/tempo-real", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    SseEmitter tempoReal(@PathVariable String id) {
        return assentos.acompanhar(id);
    }

    /** Contadores publicados no Realtime Database pela Cloud Function. */
    @GetMapping("/{id}/ocupacao")
    AssentoService.Ocupacao ocupacao(@PathVariable String id) {
        return assentos.ocupacao(id);
    }

    @PostMapping("/{id}/reservas")
    @ResponseStatus(HttpStatus.CREATED)
    Reserva reservar(@PathVariable String id, @Valid @RequestBody PedidoReserva pedido,
            @AuthenticationPrincipal Usuario usuario) {
        return assentos.reservar(id, pedido.assentos(), usuario);
    }

    @DeleteMapping("/{id}/reservas")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void liberar(@PathVariable String id, @AuthenticationPrincipal Usuario usuario) {
        assentos.liberar(id, usuario);
    }
}
