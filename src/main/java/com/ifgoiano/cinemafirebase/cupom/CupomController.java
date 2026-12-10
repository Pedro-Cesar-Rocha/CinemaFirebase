package com.ifgoiano.cinemafirebase.cupom;

import com.google.cloud.firestore.CollectionReference;
import com.ifgoiano.cinemafirebase.comum.ApiException;
import com.ifgoiano.cinemafirebase.comum.Banco;
import com.ifgoiano.cinemafirebase.comum.Mapeador;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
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

import java.time.Instant;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/cupons")
@PreAuthorize("hasRole('ADMIN')")
public class CupomController {

    public record Novo(@NotNull @Pattern(regexp = "[A-Za-z0-9]{3,20}") String codigo,
            @Min(1) @Max(100) int percentual, @NotNull Instant validoAte, @Min(1) long usosMaximos) {
    }

    public record Alteracao(@Min(1) @Max(100) int percentual, @NotNull Instant validoAte,
            @Min(1) long usosMaximos, boolean ativo) {
    }

    private final Banco banco;

    public CupomController(Banco banco) {
        this.banco = banco;
    }

    private CollectionReference cupons() {
        return banco.colecao("cupons");
    }

    @GetMapping
    List<Cupom> listar() {
        return banco.listar(cupons().limit(100), Cupom.class);
    }

    @GetMapping("/{codigo}")
    Cupom buscar(@PathVariable String codigo) {
        return banco.exigir(cupons().document(codigo.toUpperCase()), Cupom.class, "Cupom");
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    Cupom criar(@Valid @RequestBody Novo novo) {
        Cupom cupom = new Cupom(novo.codigo().toUpperCase(), novo.percentual(), novo.validoAte(),
                novo.usosMaximos(), 0, true);
        var ref = cupons().document(cupom.id());
        return banco.transacao(tx -> {
            if (tx.get(ref).get().exists()) {
                throw ApiException.conflito("Ja existe um cupom com este codigo");
            }
            tx.create(ref, Mapeador.paraMapa(cupom));
            return cupom;
        });
    }

    @PutMapping("/{codigo}")
    Cupom atualizar(@PathVariable String codigo, @Valid @RequestBody Alteracao a) {
        Cupom atual = buscar(codigo);
        Banco.aguardar(cupons().document(atual.id()).update(Map.of(
                "percentual", a.percentual(), "validoAte", Mapeador.paraFirestore(a.validoAte()),
                "usosMaximos", a.usosMaximos(), "ativo", a.ativo())));
        return buscar(codigo);
    }

    @DeleteMapping("/{codigo}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void excluir(@PathVariable String codigo) {
        Cupom atual = buscar(codigo);
        if (atual.usos() > 0) {
            throw ApiException.conflito("Cupom ja utilizado nao pode ser excluido; desative-o");
        }
        Banco.aguardar(cupons().document(atual.id()).delete());
    }
}
