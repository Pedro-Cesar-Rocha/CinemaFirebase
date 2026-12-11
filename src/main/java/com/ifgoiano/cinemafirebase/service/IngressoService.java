package com.ifgoiano.cinemafirebase.service;

import com.ifgoiano.cinemafirebase.exception.ApiException;
import com.ifgoiano.cinemafirebase.model.Cliente;
import com.ifgoiano.cinemafirebase.model.Compra;
import com.ifgoiano.cinemafirebase.model.Ingresso;
import com.ifgoiano.cinemafirebase.model.Sala;
import com.ifgoiano.cinemafirebase.repository.ClienteRepository;
import com.ifgoiano.cinemafirebase.repository.IngressoRepository;
import com.ifgoiano.cinemafirebase.repository.SalaRepository;
import com.ifgoiano.cinemafirebase.repository.SessaoRepository;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseAuthException;
import com.google.firebase.auth.UserRecord;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.List;

@Service
@RequiredArgsConstructor
public class IngressoService {

    private final IngressoRepository ingressos;
    private final SessaoRepository sessoes;
    private final SalaRepository salas;
    private final ClienteRepository clientes;
    private final FirebaseAuth auth;

    public List<Ingresso> listar() {
        return ingressos.listar();
    }

    public List<Ingresso> listarDoCliente(String uid) {
        return ingressos.listarPor("clienteId", uid);
    }

    public Ingresso buscar(String id) {
        return ingressos.buscar(id);
    }

    public Ingresso criar(Ingresso d) {
        return salvar(ingressos.novoId(), d);
    }

    /** Compra feita pelo proprio cliente, so para sessoes que ainda nao comecaram. */
    public Ingresso comprar(String uid, Compra compra) throws FirebaseAuthException {
        if (!sessoes.buscar(compra.sessaoId()).inicio().isAfter(Instant.now())) {
            throw ApiException.conflito("Esta sessao ja comecou");
        }
        // Na primeira compra, cria (ou completa, se estiver sem nome) o cliente com o mesmo ID da conta
        if (!clientes.existe(uid) || clientes.buscar(uid).nome() == null) {
            UserRecord conta = auth.getUser(uid);
            String nome = conta.getDisplayName() != null ? conta.getDisplayName() : conta.getEmail();
            clientes.salvar(new Cliente(uid, nome, conta.getEmail(), null));
        }
        return salvar(ingressos.novoId(), new Ingresso(null, compra.sessaoId(), uid, compra.assento()));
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
        Sala sala = salas.buscar(sessoes.buscar(d.sessaoId()).salaId());
        if (!sala.assentos().contains(d.assento())) {
            throw ApiException.invalido("O assento " + d.assento() + " nao existe nesta sala");
        }
        clientes.buscar(d.clienteId());
        return ingressos.salvarSeLivre(new Ingresso(id, d.sessaoId(), d.clienteId(), d.assento()));
    }
}
