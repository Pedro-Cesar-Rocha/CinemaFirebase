package com.ifgoiano.cinemafirebase.service;

import com.ifgoiano.cinemafirebase.dto.request.FilmeRequest;
import com.ifgoiano.cinemafirebase.exception.ApiException;
import com.ifgoiano.cinemafirebase.model.Filme;
import com.ifgoiano.cinemafirebase.repository.AvaliacaoRepository;
import com.ifgoiano.cinemafirebase.repository.FilmeRepository;
import com.ifgoiano.cinemafirebase.repository.PosterRepository;
import com.ifgoiano.cinemafirebase.repository.SessaoRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Set;

@Service
@RequiredArgsConstructor
public class FilmeService {

    private static final Set<String> TIPOS_IMAGEM = Set.of("image/png", "image/jpeg", "image/webp");

    private final FilmeRepository filmes;
    private final SessaoRepository sessoes;
    private final AvaliacaoRepository avaliacoes;
    private final PosterRepository posteres;

    public List<Filme> listar(Filme.Status status, String genero, String apos, int limite) {
        return filmes.listar(status, genero, apos, limite);
    }

    public Filme buscar(String id) {
        return filmes.buscar(id);
    }

    public Filme criar(FilmeRequest d) {
        Filme filme = Filme.builder()
                .id(filmes.novoId())
                .titulo(d.titulo())
                .sinopse(d.sinopse())
                .diretor(d.diretor())
                .duracaoMin(d.duracaoMin())
                .classificacao(d.classificacao())
                .generos(d.generos())
                .status(d.status())
                .criadoEm(Instant.now())
                .build();
        filmes.salvar(filme);
        return filme;
    }

    public Filme atualizar(String id, FilmeRequest d) {
        Filme atual = buscar(id);
        if (atual.duracaoMin() != d.duracaoMin() && sessoes.temFuturaDoFilme(id)) {
            throw ApiException.conflito("A duracao nao pode mudar: ha sessoes futuras para este filme");
        }
        if (d.status() == Filme.Status.ENCERRADO && sessoes.temFuturaDoFilme(id)) {
            throw ApiException.conflito("Cancele as sessoes futuras antes de encerrar o filme");
        }
        // Atualizacao parcial preserva media e total de avaliacoes, mantidos pela Cloud Function
        filmes.atualizar(id, Map.of(
                "titulo", d.titulo(), "sinopse", d.sinopse(), "diretor", d.diretor(),
                "duracaoMin", d.duracaoMin(), "classificacao", d.classificacao().name(),
                "generos", d.generos(), "status", d.status().name()));
        return buscar(id);
    }

    public void excluir(String id) {
        buscar(id);
        if (sessoes.temFuturaDoFilme(id)) {
            throw ApiException.conflito("Filme com sessoes futuras nao pode ser excluido");
        }
        avaliacoes.excluirDoFilme(id);
        posteres.excluirDoFilme(id);
        filmes.excluir(id);
    }

    public Filme salvarPoster(String id, MultipartFile arquivo) throws IOException {
        buscar(id);
        String tipo = arquivo.getContentType();
        if (arquivo.isEmpty() || tipo == null || !TIPOS_IMAGEM.contains(tipo)) {
            throw ApiException.invalido("Envie uma imagem PNG, JPEG ou WEBP");
        }
        filmes.atualizar(id, Map.of("posterUrl", posteres.enviar(id, arquivo.getBytes(), tipo)));
        return buscar(id);
    }
}
