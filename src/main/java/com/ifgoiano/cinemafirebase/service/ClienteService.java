package com.ifgoiano.cinemafirebase.service;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseAuthException;
import com.google.firebase.auth.UserRecord;
import com.ifgoiano.cinemafirebase.dto.request.PerfilRequest;
import com.ifgoiano.cinemafirebase.dto.request.RegistroRequest;
import com.ifgoiano.cinemafirebase.exception.ApiException;
import com.ifgoiano.cinemafirebase.model.Cliente;
import com.ifgoiano.cinemafirebase.model.Papel;
import com.ifgoiano.cinemafirebase.repository.Banco;
import com.ifgoiano.cinemafirebase.repository.ClienteRepository;
import com.ifgoiano.cinemafirebase.repository.IngressoRepository;
import com.ifgoiano.cinemafirebase.repository.NotificacaoRepository;
import com.ifgoiano.cinemafirebase.security.Usuario;
import com.ifgoiano.cinemafirebase.util.Cpf;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

@Service
@RequiredArgsConstructor
public class ClienteService {

    private final Banco banco;
    private final FirebaseAuth auth;
    private final ClienteRepository clientes;
    private final IngressoRepository ingressos;
    private final NotificacaoRepository notificacoes;

    public Cliente registrar(RegistroRequest r) throws FirebaseAuthException {
        String cpf = normalizarCpf(r.cpf());
        UserRecord usuario = auth.createUser(new UserRecord.CreateRequest()
                .setEmail(r.email()).setPassword(r.senha()).setDisplayName(r.nome()));
        try {
            auth.setCustomUserClaims(usuario.getUid(), Map.of("papel", Papel.CLIENTE.name()));
            banco.transacao(tx -> {
                if (clientes.cpfEmUso(tx, cpf)) {
                    throw ApiException.conflito("CPF ja cadastrado");
                }
                clientes.reservarCpf(tx, cpf, usuario.getUid());
                clientes.mesclar(tx, Cliente.builder()
                        .id(usuario.getUid())
                        .nome(r.nome())
                        .email(r.email())
                        .cpf(cpf)
                        .dataNascimento(r.dataNascimento())
                        .telefone(r.telefone())
                        .papel(Papel.CLIENTE)
                        .tokensDispositivo(List.of())
                        .criadoEm(Instant.now())
                        .build());
                return null;
            });
        } catch (RuntimeException | FirebaseAuthException e) {
            auth.deleteUser(usuario.getUid());
            clientes.excluir(usuario.getUid());
            throw e;
        }
        return buscar(usuario.getUid());
    }

    public Cliente obterOuCriar(Usuario usuario) {
        return banco.transacao(tx -> {
            var existente = clientes.procurar(tx, usuario.uid());
            if (existente.isPresent()) {
                return existente.get();
            }
            Cliente novo = Cliente.builder()
                    .id(usuario.uid())
                    .nome(usuario.nome())
                    .email(usuario.email())
                    .papel(usuario.papel())
                    .tokensDispositivo(List.of())
                    .criadoEm(Instant.now())
                    .build();
            clientes.salvar(tx, novo);
            return novo;
        });
    }

    public List<Cliente> listar(String apos, int limite) {
        return clientes.listar(apos, limite);
    }

    public Cliente buscar(String uid) {
        return clientes.buscar(uid);
    }

    /** CPF e data de nascimento, depois de informados, so mudam por um administrador. */
    public Cliente atualizar(String uid, PerfilRequest perfil, Usuario autor) throws FirebaseAuthException {
        String cpf = perfil.cpf() == null || perfil.cpf().isBlank() ? null : normalizarCpf(perfil.cpf());
        banco.transacao(tx -> {
            Cliente atual = clientes.buscar(tx, uid);
            boolean mudaCpf = cpf != null && !cpf.equals(atual.cpf());
            boolean mudaNascimento = perfil.dataNascimento() != null
                    && !Objects.equals(perfil.dataNascimento(), atual.dataNascimento());
            if (!autor.admin() && ((mudaCpf && atual.cpf() != null)
                    || (mudaNascimento && atual.dataNascimento() != null))) {
                throw ApiException.regra("CPF e data de nascimento so podem ser corrigidos por um administrador");
            }
            if (mudaCpf && clientes.cpfEmUso(tx, cpf)) {
                throw ApiException.conflito("CPF ja cadastrado");
            }
            Map<String, Object> campos = new HashMap<>();
            campos.put("nome", perfil.nome());
            if (perfil.telefone() != null) {
                campos.put("telefone", perfil.telefone());
            }
            if (mudaCpf) {
                campos.put("cpf", cpf);
                clientes.reservarCpf(tx, cpf, uid);
                if (atual.cpf() != null) {
                    clientes.liberarCpf(tx, atual.cpf());
                }
            }
            if (mudaNascimento) {
                campos.put("dataNascimento", perfil.dataNascimento().toString());
            }
            clientes.atualizar(tx, uid, campos);
            return null;
        });
        auth.updateUser(new UserRecord.UpdateRequest(uid).setDisplayName(perfil.nome()));
        return buscar(uid);
    }

    public Cliente definirPapel(String uid, Papel papel) throws FirebaseAuthException {
        buscar(uid);
        auth.setCustomUserClaims(uid, Map.of("papel", papel.name()));
        auth.revokeRefreshTokens(uid); // forca novo login para o token carregar o papel
        clientes.atualizar(uid, Map.of("papel", papel.name()));
        return buscar(uid);
    }

    public String linkRedefinicaoSenha(String uid) throws FirebaseAuthException {
        return auth.generatePasswordResetLink(buscar(uid).email());
    }

    public void excluir(String uid) throws FirebaseAuthException {
        Cliente cliente = buscar(uid);
        if (ingressos.temFuturoAtivo(uid)) {
            throw ApiException.conflito("Cancele os ingressos de sessoes futuras antes de excluir a conta");
        }
        auth.deleteUser(uid);
        notificacoes.excluirTodas(uid);
        if (cliente.cpf() != null) {
            clientes.excluirCpf(cliente.cpf());
        }
        clientes.excluir(uid);
    }

    private static String normalizarCpf(String cpf) {
        String digitos = cpf.replaceAll("\\D", "");
        if (!Cpf.valido(digitos)) {
            throw ApiException.invalido("CPF invalido");
        }
        return digitos;
    }
}
