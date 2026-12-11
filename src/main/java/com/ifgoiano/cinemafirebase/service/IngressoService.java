package com.ifgoiano.cinemafirebase.service;

import com.ifgoiano.cinemafirebase.exception.ApiException;
import com.ifgoiano.cinemafirebase.model.Ingresso;
import com.ifgoiano.cinemafirebase.repository.ClienteRepository;
import com.ifgoiano.cinemafirebase.repository.IngressoRepository;
import com.ifgoiano.cinemafirebase.repository.SessaoRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
@RequiredArgsConstructor
public class IngressoService {

    private final IngressoRepository ingressos;
    private final SessaoRepository sessoes;
    private final ClienteRepository clientes;

    public List<Ingresso> listar() {
        return ingressos.listar();
    }

    public Ingresso buscar(String id) {
        return ingressos.buscar(id);
    }

    public Ingresso criar(Ingresso d) {
        return salvar(ingressos.novoId(), d);
    }

    public Ingresso atualizar(String id, Ingresso d) {
        buscar(id);
        return salvar(id, d);
    }

    public void excluir(String id) {
        buscar(id);
        ingressos.excluir(id);
    }

    private Ingresso salvar(String id, Ingresso d) {
        sessoes.buscar(d.sessaoId());
        clientes.buscar(d.clienteId());
        boolean ocupado = ingressos.listarPor("sessaoId", d.sessaoId()).stream()
                .anyMatch(i -> !i.id().equals(id) && d.assento().equals(i.assento()));
        if (ocupado) {
            throw ApiException.conflito("Assento " + d.assento() + " ja vendido nesta sessao");
        }
        return ingressos.salvar(new Ingresso(id, d.sessaoId(), d.clienteId(), d.assento()));
    }
}
