package com.ifgoiano.cinemafirebase.service;

import com.ifgoiano.cinemafirebase.dto.request.PedidoRequest;
import com.ifgoiano.cinemafirebase.exception.ApiException;
import com.ifgoiano.cinemafirebase.model.Pedido;
import com.ifgoiano.cinemafirebase.model.Produto;
import com.ifgoiano.cinemafirebase.repository.Banco;
import com.ifgoiano.cinemafirebase.repository.PedidoRepository;
import com.ifgoiano.cinemafirebase.repository.ProdutoRepository;
import com.ifgoiano.cinemafirebase.security.Usuario;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class PedidoService {

    private final Banco banco;
    private final PedidoRepository pedidos;
    private final ProdutoRepository produtos;

    /** Baixa o estoque e cria o pedido na mesma transacao. */
    public Pedido criar(PedidoRequest novo, Usuario usuario) {
        Map<String, Long> quantidades = new LinkedHashMap<>();
        novo.itens().forEach(i -> quantidades.merge(i.produtoId(), i.quantidade(), Long::sum));
        String id = pedidos.novoId();

        return banco.transacao(tx -> {
            List<Pedido.Item> itens = new ArrayList<>();
            long total = 0;
            for (var entrada : quantidades.entrySet()) {
                Produto produto = produtos.buscar(tx, entrada.getKey());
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
                produtos.somarEstoque(tx, item.produtoId(), -item.quantidade());
            }
            Pedido pedido = Pedido.builder()
                    .id(id)
                    .clienteId(usuario.uid())
                    .itens(itens)
                    .totalCentavos(total)
                    .status(Pedido.Status.PENDENTE)
                    .criadoEm(Instant.now())
                    .build();
            pedidos.criar(tx, pedido);
            return pedido;
        });
    }

    public List<Pedido> listar(Usuario usuario) {
        return pedidos.listarRecentes(usuario.equipe() ? null : usuario.uid());
    }

    public Pedido buscar(String id, Usuario usuario) {
        Pedido pedido = pedidos.buscar(id);
        exigirDono(pedido, usuario);
        return pedido;
    }

    public Pedido entregar(String id, Usuario usuario) {
        banco.transacao(tx -> {
            exigirPendente(pedidos.buscar(tx, id));
            pedidos.atualizar(tx, id, Map.of("status", Pedido.Status.ENTREGUE.name()));
            return null;
        });
        return buscar(id, usuario);
    }

    /** Cancela um pedido pendente e devolve o estoque. */
    public Pedido cancelar(String id, Usuario usuario) {
        banco.transacao(tx -> {
            Pedido pedido = pedidos.buscar(tx, id);
            exigirDono(pedido, usuario);
            exigirPendente(pedido);
            // Transacoes do Firestore exigem todas as leituras antes das escritas
            List<Pedido.Item> existentes = new ArrayList<>();
            for (var item : pedido.itens()) {
                if (produtos.existe(tx, item.produtoId())) {
                    existentes.add(item);
                }
            }
            existentes.forEach(item -> produtos.somarEstoque(tx, item.produtoId(), item.quantidade()));
            pedidos.atualizar(tx, id, Map.of("status", Pedido.Status.CANCELADO.name()));
            return null;
        });
        return buscar(id, usuario);
    }

    public void excluir(String id) {
        if (pedidos.buscar(id).status() != Pedido.Status.CANCELADO) {
            throw ApiException.conflito("Somente pedidos cancelados podem ser excluidos");
        }
        pedidos.excluir(id);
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
