package com.ifgoiano.cinemafirebase.bomboniere;

import com.google.cloud.firestore.CollectionReference;
import com.google.cloud.firestore.DocumentSnapshot;
import com.google.cloud.firestore.FieldValue;
import com.google.cloud.firestore.Query;
import com.ifgoiano.cinemafirebase.comum.ApiException;
import com.ifgoiano.cinemafirebase.comum.Banco;
import com.ifgoiano.cinemafirebase.comum.Mapeador;
import com.ifgoiano.cinemafirebase.seguranca.Usuario;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.time.Instant;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/pedidos")
public class PedidoController {

    public record ItemNovo(@NotBlank String produtoId, @Min(1) @Max(20) long quantidade) {
    }

    public record Novo(@NotEmpty List<@Valid ItemNovo> itens) {
    }

    private final Banco banco;

    public PedidoController(Banco banco) {
        this.banco = banco;
    }

    private CollectionReference pedidos() {
        return banco.colecao("pedidos");
    }

    /** Baixa o estoque e cria o pedido na mesma transacao. */
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    Pedido criar(@Valid @RequestBody Novo novo, @AuthenticationPrincipal Usuario usuario) {
        Map<String, Long> quantidades = new LinkedHashMap<>();
        novo.itens().forEach(i -> quantidades.merge(i.produtoId(), i.quantidade(), Long::sum));
        var ref = pedidos().document();

        return banco.transacao(tx -> {
            List<Pedido.Item> itens = new ArrayList<>();
            long total = 0;
            for (var entrada : quantidades.entrySet()) {
                Produto produto = Banco.exigir(
                        tx.get(banco.colecao("produtos").document(entrada.getKey())).get(), Produto.class, "Produto");
                long quantidade = entrada.getValue();
                if (!produto.ativo()) {
                    throw ApiException.regra(produto.nome() + " esta indisponivel");
                }
                if (produto.estoque() < quantidade) {
                    throw ApiException.conflito("Estoque insuficiente de " + produto.nome());
                }
                itens.add(new Pedido.Item(produto.id(), produto.nome(), quantidade, produto.precoCentavos()));
                total += produto.precoCentavos() * quantidade;
            }
            for (var item : itens) {
                tx.update(banco.colecao("produtos").document(item.produtoId()), "estoque",
                        FieldValue.increment(-item.quantidade()));
            }
            Pedido pedido = new Pedido(ref.getId(), usuario.uid(), itens, total, Pedido.Status.PENDENTE,
                    Instant.now());
            tx.create(ref, Mapeador.paraMapa(pedido));
            return pedido;
        });
    }

    @GetMapping
    List<Pedido> listar(@AuthenticationPrincipal Usuario usuario) {
        Query consulta = usuario.equipe() ? pedidos() : pedidos().whereEqualTo("clienteId", usuario.uid());
        return banco.listar(consulta.orderBy("criadoEm", Query.Direction.DESCENDING).limit(100), Pedido.class);
    }

    @GetMapping("/{id}")
    Pedido buscar(@PathVariable String id, @AuthenticationPrincipal Usuario usuario) {
        Pedido pedido = banco.exigir(pedidos().document(id), Pedido.class, "Pedido");
        exigirDono(pedido, usuario);
        return pedido;
    }

    @PostMapping("/{id}/entregar")
    @PreAuthorize("hasAnyRole('ADMIN','ATENDENTE')")
    Pedido entregar(@PathVariable String id, @AuthenticationPrincipal Usuario usuario) {
        var ref = pedidos().document(id);
        banco.transacao(tx -> {
            exigirPendente(Banco.exigir(tx.get(ref).get(), Pedido.class, "Pedido"));
            tx.update(ref, "status", Pedido.Status.ENTREGUE.name());
            return null;
        });
        return buscar(id, usuario);
    }

    /** Cancela um pedido pendente e devolve o estoque. */
    @PostMapping("/{id}/cancelar")
    Pedido cancelar(@PathVariable String id, @AuthenticationPrincipal Usuario usuario) {
        var ref = pedidos().document(id);
        banco.transacao(tx -> {
            Pedido pedido = Banco.exigir(tx.get(ref).get(), Pedido.class, "Pedido");
            exigirDono(pedido, usuario);
            exigirPendente(pedido);
            List<DocumentSnapshot> produtos = new ArrayList<>();
            for (var item : pedido.itens()) {
                produtos.add(tx.get(banco.colecao("produtos").document(item.produtoId())).get());
            }
            for (int i = 0; i < produtos.size(); i++) {
                if (produtos.get(i).exists()) {
                    tx.update(produtos.get(i).getReference(), "estoque",
                            FieldValue.increment(pedido.itens().get(i).quantidade()));
                }
            }
            tx.update(ref, "status", Pedido.Status.CANCELADO.name());
            return null;
        });
        return buscar(id, usuario);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PreAuthorize("hasRole('ADMIN')")
    void excluir(@PathVariable String id) {
        Pedido pedido = banco.exigir(pedidos().document(id), Pedido.class, "Pedido");
        if (pedido.status() != Pedido.Status.CANCELADO) {
            throw ApiException.conflito("Somente pedidos cancelados podem ser excluidos");
        }
        Banco.aguardar(pedidos().document(id).delete());
    }

    private void exigirDono(Pedido pedido, Usuario usuario) {
        if (!usuario.equipe() && !pedido.clienteId().equals(usuario.uid())) {
            throw ApiException.proibido("Este pedido pertence a outro cliente");
        }
    }

    private void exigirPendente(Pedido pedido) {
        if (pedido.status() != Pedido.Status.PENDENTE) {
            throw ApiException.conflito("O pedido nao esta pendente");
        }
    }
}
