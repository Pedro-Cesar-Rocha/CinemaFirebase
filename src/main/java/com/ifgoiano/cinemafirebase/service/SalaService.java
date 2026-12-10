package com.ifgoiano.cinemafirebase.service;

import com.ifgoiano.cinemafirebase.dto.request.SalaRequest;
import com.ifgoiano.cinemafirebase.exception.ApiException;
import com.ifgoiano.cinemafirebase.model.Sala;
import com.ifgoiano.cinemafirebase.repository.Banco;
import com.ifgoiano.cinemafirebase.repository.SalaRepository;
import com.ifgoiano.cinemafirebase.repository.SessaoRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
@RequiredArgsConstructor
public class SalaService {

    private final Banco banco;
    private final SalaRepository salas;
    private final SessaoRepository sessoes;

    public List<Sala> listar() {
        return salas.listarPorNome();
    }

    public Sala buscar(String id) {
        return salas.buscar(id);
    }

    public Sala criar(SalaRequest dados) {
        return gravar(salas.novoId(), dados, 0);
    }

    public Sala atualizar(String id, SalaRequest dados) {
        Sala atual = buscar(id);
        boolean mudouEstrutura = atual.fileiras() != dados.fileiras()
                || atual.assentosPorFileira() != dados.assentosPorFileira()
                || atual.tipo() != dados.tipo()
                || !dados.ativa();
        if (mudouEstrutura && sessoes.temFuturaDaSala(id)) {
            throw ApiException.conflito("A sala tem sessoes futuras: layout, tipo e situacao nao podem mudar");
        }
        return gravar(id, dados, atual.agendaVersao());
    }

    public void excluir(String id) {
        buscar(id);
        if (sessoes.temFuturaDaSala(id)) {
            throw ApiException.conflito("Sala com sessoes futuras nao pode ser excluida");
        }
        salas.excluir(id);
    }

    private Sala gravar(String id, SalaRequest d, long agendaVersao) {
        List<String> pcd = d.assentosPcd() == null ? List.of() : d.assentosPcd();
        Sala sala = Sala.builder()
                .id(id)
                .nome(d.nome().trim())
                .tipo(d.tipo())
                .fileiras(d.fileiras())
                .assentosPorFileira(d.assentosPorFileira())
                .assentosPcd(pcd)
                .ativa(d.ativa())
                .agendaVersao(agendaVersao)
                .build();
        if (!sala.assentos().containsAll(pcd)) {
            throw ApiException.invalido("Ha assentos PCD fora do layout da sala");
        }
        return banco.transacao(tx -> {
            if (salas.nomeEmUso(tx, sala.nome(), id)) {
                throw ApiException.conflito("Ja existe uma sala com este nome");
            }
            salas.salvar(tx, sala);
            return sala;
        });
    }
}
