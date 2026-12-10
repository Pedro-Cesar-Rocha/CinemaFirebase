package com.ifgoiano.cinemafirebase.filme;

import com.ifgoiano.cinemafirebase.comum.ApiException;
import com.ifgoiano.cinemafirebase.comum.Banco;
import com.ifgoiano.cinemafirebase.seguranca.Usuario;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Size;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.time.Instant;
import java.util.List;

/** Avaliacoes ficam na subcolecao filmes/{filmeId}/avaliacoes/{uid}: uma por cliente. */
@RestController
public class AvaliacaoController {

    public record Avaliacao(String id, String filmeId, String clienteId, String clienteNome, int nota,
            String comentario, Instant atualizadoEm) {
    }

    public record Dados(@Min(1) @Max(5) int nota, @Size(max = 500) String comentario) {
    }

    private final Banco banco;

    public AvaliacaoController(Banco banco) {
        this.banco = banco;
    }

    @GetMapping("/api/filmes/{filmeId}/avaliacoes")
    List<Avaliacao> listar(@PathVariable String filmeId) {
        return banco.listar(banco.colecao("filmes").document(filmeId).collection("avaliacoes").limit(100),
                Avaliacao.class);
    }

    /** Consulta de grupo de colecoes: todas as avaliacoes do usuario, em qualquer filme. */
    @GetMapping("/api/avaliacoes/minhas")
    List<Avaliacao> minhas(@AuthenticationPrincipal Usuario usuario) {
        return banco.listar(banco.db().collectionGroup("avaliacoes").whereEqualTo("clienteId", usuario.uid()),
                Avaliacao.class);
    }

    @PutMapping("/api/filmes/{filmeId}/avaliacoes/minha")
    Avaliacao avaliar(@PathVariable String filmeId, @Valid @RequestBody Dados dados,
            @AuthenticationPrincipal Usuario usuario) {
        var filme = banco.colecao("filmes").document(filmeId);
        banco.exigir(filme, Filme.class, "Filme");
        boolean assistiu = !Banco.aguardar(banco.colecao("ingressos")
                .whereEqualTo("clienteId", usuario.uid())
                .whereEqualTo("filmeId", filmeId)
                .whereEqualTo("status", "UTILIZADO")
                .limit(1).get()).isEmpty();
        if (!assistiu) {
            throw ApiException.regra("So quem assistiu ao filme (ingresso validado) pode avalia-lo");
        }
        Avaliacao avaliacao = new Avaliacao(usuario.uid(), filmeId, usuario.uid(), usuario.nome(), dados.nota(),
                dados.comentario(), Instant.now());
        banco.salvar(filme.collection("avaliacoes").document(usuario.uid()), avaliacao);
        return avaliacao;
    }

    @DeleteMapping("/api/filmes/{filmeId}/avaliacoes/minha")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void excluirMinha(@PathVariable String filmeId, @AuthenticationPrincipal Usuario usuario) {
        excluir(filmeId, usuario.uid());
    }

    @DeleteMapping("/api/filmes/{filmeId}/avaliacoes/{uid}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PreAuthorize("hasRole('ADMIN')")
    void moderar(@PathVariable String filmeId, @PathVariable String uid) {
        excluir(filmeId, uid);
    }

    private void excluir(String filmeId, String uid) {
        var ref = banco.colecao("filmes").document(filmeId).collection("avaliacoes").document(uid);
        banco.exigir(ref, Avaliacao.class, "Avaliacao");
        Banco.aguardar(ref.delete());
    }
}
