package com.ifgoiano.cinemafirebase.sala;

import com.google.cloud.Timestamp;
import com.google.cloud.firestore.CollectionReference;
import com.ifgoiano.cinemafirebase.comum.ApiException;
import com.ifgoiano.cinemafirebase.comum.Banco;
import com.ifgoiano.cinemafirebase.comum.Mapeador;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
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
@RequestMapping("/api/salas")
public class SalaController {

    public record Dados(
            @NotBlank String nome,
            @NotNull Sala.Tipo tipo,
            @Min(1) @Max(26) int fileiras,
            @Min(1) @Max(30) int assentosPorFileira,
            List<String> assentosPcd,
            boolean ativa) {
    }

    private final Banco banco;

    public SalaController(Banco banco) {
        this.banco = banco;
    }

    private CollectionReference salas() {
        return banco.colecao("salas");
    }

    @GetMapping
    List<Sala> listar() {
        return banco.listar(salas().orderBy("nome"), Sala.class);
    }

    @GetMapping("/{id}")
    Sala buscar(@PathVariable String id) {
        return banco.exigir(salas().document(id), Sala.class, "Sala");
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasRole('ADMIN')")
    Sala criar(@Valid @RequestBody Dados dados) {
        return gravar(salas().document().getId(), dados, 0);
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    Sala atualizar(@PathVariable String id, @Valid @RequestBody Dados dados) {
        Sala atual = buscar(id);
        boolean mudouEstrutura = atual.fileiras() != dados.fileiras()
                || atual.assentosPorFileira() != dados.assentosPorFileira()
                || atual.tipo() != dados.tipo()
                || !dados.ativa();
        if (mudouEstrutura && temSessaoFutura(id)) {
            throw ApiException.conflito("A sala tem sessoes futuras: layout, tipo e situacao nao podem mudar");
        }
        return gravar(id, dados, atual.agendaVersao());
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PreAuthorize("hasRole('ADMIN')")
    void excluir(@PathVariable String id) {
        buscar(id);
        if (temSessaoFutura(id)) {
            throw ApiException.conflito("Sala com sessoes futuras nao pode ser excluida");
        }
        Banco.aguardar(salas().document(id).delete());
    }

    private Sala gravar(String id, Dados d, long agendaVersao) {
        List<String> pcd = d.assentosPcd() == null ? List.of() : d.assentosPcd();
        Sala sala = new Sala(id, d.nome().trim(), d.tipo(), d.fileiras(), d.assentosPorFileira(), pcd, d.ativa(),
                agendaVersao);
        if (!sala.assentos().containsAll(pcd)) {
            throw ApiException.invalido("Ha assentos PCD fora do layout da sala");
        }
        return banco.transacao(tx -> {
            boolean nomeEmUso = tx.get(salas().whereEqualTo("nome", sala.nome())).get().getDocuments().stream()
                    .anyMatch(doc -> !doc.getId().equals(id));
            if (nomeEmUso) {
                throw ApiException.conflito("Ja existe uma sala com este nome");
            }
            tx.set(salas().document(id), Mapeador.paraMapa(sala));
            return sala;
        });
    }

    private boolean temSessaoFutura(String salaId) {
        return Banco.aguardar(banco.colecao("sessoes")
                        .whereEqualTo("salaId", salaId)
                        .whereGreaterThan("inicio", Timestamp.now())
                        .get())
                .getDocuments().stream()
                .anyMatch(d -> "ABERTA".equals(d.getString("status")));
    }
}
