package com.ifgoiano.cinemafirebase.service;

import com.ifgoiano.cinemafirebase.exception.ApiException;
import com.ifgoiano.cinemafirebase.model.Sala;
import com.ifgoiano.cinemafirebase.repository.SalaRepository;
import com.ifgoiano.cinemafirebase.repository.SessaoRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
@RequiredArgsConstructor
public class SalaService {

    private final SalaRepository salas;
    private final SessaoRepository dependentes;

    public List<Sala> listar() {
        return salas.listar();
    }

    public Sala buscar(String id) {
        return salas.buscar(id);
    }

    public Sala criar(Sala d) {
        return salas.salvar(new Sala(salas.novoId(), d.nome(), d.fileiras(), d.assentosPorFileira()));
    }

    public Sala atualizar(String id, Sala d) {
        buscar(id);
        return salas.salvar(new Sala(id, d.nome(), d.fileiras(), d.assentosPorFileira()));
    }

    public void excluir(String id) {
        buscar(id);
        if (!dependentes.listarPor("salaId", id).isEmpty()) {
            throw ApiException.conflito("Exclua antes as sessoes desta sala");
        }
        salas.excluir(id);
    }
}
