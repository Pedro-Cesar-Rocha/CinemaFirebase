package com.ifgoiano.cinemafirebase.service;

import com.ifgoiano.cinemafirebase.exception.ApiException;
import com.ifgoiano.cinemafirebase.model.Ingresso;
import com.ifgoiano.cinemafirebase.model.Sessao;
import com.ifgoiano.cinemafirebase.repository.FilmeRepository;
import com.ifgoiano.cinemafirebase.repository.IngressoRepository;
import com.ifgoiano.cinemafirebase.repository.SalaRepository;
import com.ifgoiano.cinemafirebase.repository.SessaoRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
@RequiredArgsConstructor
public class SessaoService {

    private final SessaoRepository sessoes;
    private final FilmeRepository filmes;
    private final SalaRepository salas;
    private final IngressoRepository ingressos;

    public List<Sessao> listar() {
        return sessoes.listar();
    }

    public Sessao buscar(String id) {
        return sessoes.buscar(id);
    }

    public Sessao criar(Sessao d) {
        return salvar(sessoes.novoId(), d);
    }

    public Sessao atualizar(String id, Sessao d) {
        buscar(id);
        return salvar(id, d);
    }

    public void excluir(String id) {
        buscar(id);
        if (!ingressos.listarPor("sessaoId", id).isEmpty()) {
            throw ApiException.conflito("Exclua antes os ingressos desta sessao");
        }
        sessoes.excluir(id);
    }

    public List<String> assentosLivres(String id) {
        var vendidos = ingressos.listarPor("sessaoId", id).stream().map(Ingresso::assento).toList();
        return salas.buscar(buscar(id).salaId()).assentos().stream()
                .filter(assento -> !vendidos.contains(assento))
                .toList();
    }

    private Sessao salvar(String id, Sessao d) {
        // Os documentos referenciados precisam existir (404 caso contrario)
        filmes.buscar(d.filmeId());
        salas.buscar(d.salaId());
        return sessoes.salvar(new Sessao(id, d.filmeId(), d.salaId(), d.inicio(), d.precoCentavos()));
    }
}
