package com.ifgoiano.cinemafirebase.service;

import com.ifgoiano.cinemafirebase.dto.request.AvaliacaoRequest;
import com.ifgoiano.cinemafirebase.exception.ApiException;
import com.ifgoiano.cinemafirebase.model.Avaliacao;
import com.ifgoiano.cinemafirebase.repository.AvaliacaoRepository;
import com.ifgoiano.cinemafirebase.repository.FilmeRepository;
import com.ifgoiano.cinemafirebase.repository.IngressoRepository;
import com.ifgoiano.cinemafirebase.security.Usuario;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.List;

@Service
@RequiredArgsConstructor
public class AvaliacaoService {

    private final AvaliacaoRepository avaliacoes;
    private final FilmeRepository filmes;
    private final IngressoRepository ingressos;

    public List<Avaliacao> doFilme(String filmeId) {
        return avaliacoes.doFilme(filmeId);
    }

    public List<Avaliacao> doCliente(String uid) {
        return avaliacoes.doCliente(uid);
    }

    public Avaliacao avaliar(String filmeId, AvaliacaoRequest dados, Usuario usuario) {
        filmes.buscar(filmeId);
        if (!ingressos.assistiu(usuario.uid(), filmeId)) {
            throw ApiException.regra("So quem assistiu ao filme (ingresso validado) pode avalia-lo");
        }
        Avaliacao avaliacao = Avaliacao.builder()
                .id(usuario.uid())
                .filmeId(filmeId)
                .clienteId(usuario.uid())
                .clienteNome(usuario.nome())
                .nota(dados.nota())
                .comentario(dados.comentario())
                .atualizadoEm(Instant.now())
                .build();
        avaliacoes.salvar(avaliacao);
        return avaliacao;
    }

    public void excluir(String filmeId, String uid) {
        avaliacoes.buscar(filmeId, uid);
        avaliacoes.excluir(filmeId, uid);
    }
}
