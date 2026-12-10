package com.ifgoiano.cinemafirebase.service;

import com.ifgoiano.cinemafirebase.dto.request.ProdutoRequest;
import com.ifgoiano.cinemafirebase.model.Produto;
import com.ifgoiano.cinemafirebase.repository.ProdutoRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
@RequiredArgsConstructor
public class ProdutoService {

    private final ProdutoRepository produtos;

    public List<Produto> listar(Produto.Categoria categoria) {
        return produtos.listar(categoria);
    }

    public Produto buscar(String id) {
        return produtos.buscar(id);
    }

    public Produto criar(ProdutoRequest dados) {
        return gravar(produtos.novoId(), dados);
    }

    public Produto atualizar(String id, ProdutoRequest dados) {
        buscar(id);
        return gravar(id, dados);
    }

    public void excluir(String id) {
        buscar(id);
        produtos.excluir(id);
    }

    private Produto gravar(String id, ProdutoRequest d) {
        Produto produto = Produto.builder()
                .id(id)
                .nome(d.nome())
                .categoria(d.categoria())
                .precoCentavos(d.precoCentavos())
                .estoque(d.estoque())
                .ativo(d.ativo())
                .build();
        produtos.salvar(produto);
        return produto;
    }
}
