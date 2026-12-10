package com.ifgoiano.cinemafirebase.notificacao;

import com.google.cloud.firestore.CollectionReference;
import com.google.cloud.firestore.Query;
import com.ifgoiano.cinemafirebase.comum.Banco;
import com.ifgoiano.cinemafirebase.seguranca.Usuario;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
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

import java.time.Instant;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/notificacoes")
public class NotificacaoController {

    public record Notificacao(String id, String titulo, String corpo, boolean lida, Instant criadoEm) {
    }

    public record Dispositivo(@NotBlank String token) {
    }

    public record Campanha(@NotBlank String titulo, @NotBlank String corpo) {
    }

    private final Banco banco;
    private final NotificacaoService service;

    public NotificacaoController(Banco banco, NotificacaoService service) {
        this.banco = banco;
        this.service = service;
    }

    private CollectionReference doUsuario(Usuario usuario) {
        return banco.colecao("clientes").document(usuario.uid()).collection("notificacoes");
    }

    @GetMapping
    List<Notificacao> listar(@AuthenticationPrincipal Usuario usuario) {
        return banco.listar(doUsuario(usuario).orderBy("criadoEm", Query.Direction.DESCENDING).limit(50),
                Notificacao.class);
    }

    @PutMapping("/{id}/lida")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void marcarLida(@PathVariable String id, @AuthenticationPrincipal Usuario usuario) {
        var ref = doUsuario(usuario).document(id);
        banco.exigir(ref, Notificacao.class, "Notificacao");
        Banco.aguardar(ref.update("lida", true));
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void excluir(@PathVariable String id, @AuthenticationPrincipal Usuario usuario) {
        var ref = doUsuario(usuario).document(id);
        banco.exigir(ref, Notificacao.class, "Notificacao");
        Banco.aguardar(ref.delete());
    }

    @PostMapping("/dispositivos")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void registrar(@Valid @RequestBody Dispositivo d, @AuthenticationPrincipal Usuario usuario) throws Exception {
        service.registrarDispositivo(usuario.uid(), d.token());
    }

    @DeleteMapping("/dispositivos")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void remover(@Valid @RequestBody Dispositivo d, @AuthenticationPrincipal Usuario usuario) throws Exception {
        service.removerDispositivo(usuario.uid(), d.token());
    }

    @PostMapping("/campanhas")
    @PreAuthorize("hasRole('ADMIN')")
    Map<String, String> campanha(@Valid @RequestBody Campanha c) throws Exception {
        return Map.of("messageId", service.campanha(c.titulo(), c.corpo()));
    }
}
