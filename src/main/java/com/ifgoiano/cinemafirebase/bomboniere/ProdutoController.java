package com.ifgoiano.cinemafirebase.bomboniere;

import com.google.cloud.firestore.CollectionReference;
import com.google.cloud.firestore.Query;
import com.ifgoiano.cinemafirebase.comum.Banco;
import jakarta.validation.Valid;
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
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/produtos")
public class ProdutoController {

    public record Dados(@NotBlank String nome, @NotNull Produto.Categoria categoria, @Min(1) long precoCentavos,
            @Min(0) long estoque, boolean ativo) {
    }

    private final Banco banco;

    public ProdutoController(Banco banco) {
        this.banco = banco;
    }

    private CollectionReference produtos() {
        return banco.colecao("produtos");
    }

    @GetMapping
    List<Produto> listar(@RequestParam(required = false) Produto.Categoria categoria) {
        Query consulta = produtos();
        if (categoria != null) {
            consulta = consulta.whereEqualTo("categoria", categoria.name());
        }
        return banco.listar(consulta.limit(100), Produto.class);
    }

    @GetMapping("/{id}")
    Produto buscar(@PathVariable String id) {
        return banco.exigir(produtos().document(id), Produto.class, "Produto");
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasRole('ADMIN')")
    Produto criar(@Valid @RequestBody Dados dados) {
        return gravar(produtos().document().getId(), dados);
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    Produto atualizar(@PathVariable String id, @Valid @RequestBody Dados dados) {
        buscar(id);
        return gravar(id, dados);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PreAuthorize("hasRole('ADMIN')")
    void excluir(@PathVariable String id) {
        buscar(id);
        Banco.aguardar(produtos().document(id).delete());
    }

    private Produto gravar(String id, Dados d) {
        Produto produto = new Produto(id, d.nome(), d.categoria(), d.precoCentavos(), d.estoque(), d.ativo());
        banco.salvar(produtos().document(id), produto);
        return produto;
    }
}
