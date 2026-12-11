package com.ifgoiano.cinemafirebase.service;

import com.ifgoiano.cinemafirebase.exception.ApiException;
import com.ifgoiano.cinemafirebase.model.Cliente;
import com.ifgoiano.cinemafirebase.repository.ClienteRepository;
import com.ifgoiano.cinemafirebase.repository.IngressoRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
@RequiredArgsConstructor
public class ClienteService {

    private final ClienteRepository clientes;
    private final IngressoRepository dependentes;

    public List<Cliente> listar() {
        return clientes.listar();
    }

    public Cliente buscar(String id) {
        return clientes.buscar(id);
    }

    public Cliente criar(Cliente d) {
        return clientes.salvar(new Cliente(clientes.novoId(), d.nome(), d.email(), d.telefone()));
    }

    public Cliente atualizar(String id, Cliente d) {
        buscar(id);
        return clientes.salvar(new Cliente(id, d.nome(), d.email(), d.telefone()));
    }

    public void excluir(String id) {
        buscar(id);
        if (!dependentes.listarPor("clienteId", id).isEmpty()) {
            throw ApiException.conflito("Exclua antes os ingressos deste cliente");
        }
        clientes.excluir(id);
    }
}
