package com.ifgoiano.cinemafirebase.service;

import com.ifgoiano.cinemafirebase.exception.ApiException;
import com.ifgoiano.cinemafirebase.model.Filme;
import com.ifgoiano.cinemafirebase.repository.FilmeRepository;
import com.ifgoiano.cinemafirebase.repository.FotoRepository;
import com.ifgoiano.cinemafirebase.repository.SessaoRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.List;
import java.util.Set;

@Service
@RequiredArgsConstructor
public class FilmeService {

    private static final Set<String> TIPOS_IMAGEM = Set.of("image/png", "image/jpeg", "image/webp");

    private final FilmeRepository filmes;
    private final SessaoRepository sessoes;
    private final FotoRepository fotos;

    public List<Filme> listar() {
        return filmes.listar();
    }

    public Filme buscar(String id) {
        return filmes.buscar(id);
    }

    public Filme criar(Filme d) {
        return filmes.salvar(new Filme(filmes.novoId(), d.titulo(), d.sinopse(), d.diretor(), d.duracaoMin(), null));
    }

    public Filme atualizar(String id, Filme d) {
        String foto = buscar(id).posterUrl();
        return filmes.salvar(new Filme(id, d.titulo(), d.sinopse(), d.diretor(), d.duracaoMin(), foto));
    }

    public void excluir(String id) {
        buscar(id);
        if (!sessoes.listarPor("filmeId", id).isEmpty()) {
            throw ApiException.conflito("Exclua antes as sessoes deste filme");
        }
        fotos.excluir(id);
        filmes.excluir(id);
    }

    public Filme salvarFoto(String id, MultipartFile arquivo) throws IOException {
        Filme f = buscar(id);
        String tipo = arquivo.getContentType();
        if (arquivo.isEmpty() || tipo == null || !TIPOS_IMAGEM.contains(tipo)) {
            throw ApiException.invalido("Envie uma imagem PNG, JPEG ou WEBP");
        }
        String url = fotos.enviar(id, arquivo.getBytes(), tipo);
        return filmes.salvar(new Filme(id, f.titulo(), f.sinopse(), f.diretor(), f.duracaoMin(), url));
    }
}
