package com.ifgoiano.cinemafirebase.cliente;

import com.google.cloud.Timestamp;
import com.google.cloud.firestore.CollectionReference;
import com.google.cloud.firestore.SetOptions;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseAuthException;
import com.google.firebase.auth.UserRecord;
import com.ifgoiano.cinemafirebase.comum.ApiException;
import com.ifgoiano.cinemafirebase.comum.Banco;
import com.ifgoiano.cinemafirebase.comum.Mapeador;
import com.ifgoiano.cinemafirebase.seguranca.Papel;
import com.ifgoiano.cinemafirebase.seguranca.Usuario;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

@Service
public class ClienteService {

    private final Banco banco;
    private final FirebaseAuth auth;

    public ClienteService(Banco banco, FirebaseAuth auth) {
        this.banco = banco;
        this.auth = auth;
    }

    private CollectionReference clientes() {
        return banco.colecao("clientes");
    }

    public Cliente registrar(ClienteController.Registro r) throws FirebaseAuthException {
        String cpf = normalizarCpf(r.cpf());
        UserRecord usuario = auth.createUser(new UserRecord.CreateRequest()
                .setEmail(r.email()).setPassword(r.senha()).setDisplayName(r.nome()));
        try {
            auth.setCustomUserClaims(usuario.getUid(), Map.of("papel", Papel.CLIENTE.name()));
            var ref = clientes().document(usuario.getUid());
            var cpfRef = banco.colecao("cpfs").document(cpf);
            banco.transacao(tx -> {
                if (tx.get(cpfRef).get().exists()) {
                    throw ApiException.conflito("CPF ja cadastrado");
                }
                tx.create(cpfRef, Map.of("uid", usuario.getUid()));
                // merge: a Cloud Function de criacao de usuario pode ter gravado o esqueleto antes
                tx.set(ref, Mapeador.paraMapa(new Cliente(usuario.getUid(), r.nome(), r.email(), cpf,
                        r.dataNascimento(), r.telefone(), Papel.CLIENTE, 0, List.of(), Instant.now())),
                        SetOptions.merge());
                return null;
            });
        } catch (RuntimeException | FirebaseAuthException e) {
            auth.deleteUser(usuario.getUid());
            Banco.aguardar(clientes().document(usuario.getUid()).delete());
            throw e;
        }
        return buscar(usuario.getUid());
    }

    public Cliente obterOuCriar(Usuario usuario) {
        var ref = clientes().document(usuario.uid());
        return banco.transacao(tx -> {
            var existente = Banco.ler(tx.get(ref).get(), Cliente.class);
            if (existente.isPresent()) {
                return existente.get();
            }
            Cliente novo = new Cliente(usuario.uid(), usuario.nome(), usuario.email(), null, null, null,
                    usuario.papel(), 0, List.of(), Instant.now());
            tx.set(ref, Mapeador.paraMapa(novo));
            return novo;
        });
    }

    public List<Cliente> listar(String apos, int limite) {
        return banco.pagina(clientes(), clientes(), apos, limite, Cliente.class);
    }

    public Cliente buscar(String uid) {
        return banco.exigir(clientes().document(uid), Cliente.class, "Cliente");
    }

    /** CPF e data de nascimento, depois de informados, so mudam por um administrador. */
    public Cliente atualizar(String uid, ClienteController.Perfil perfil, Usuario autor)
            throws FirebaseAuthException {
        String cpf = perfil.cpf() == null || perfil.cpf().isBlank() ? null : normalizarCpf(perfil.cpf());
        var ref = clientes().document(uid);
        banco.transacao(tx -> {
            Cliente atual = Banco.exigir(tx.get(ref).get(), Cliente.class, "Cliente");
            boolean mudaCpf = cpf != null && !cpf.equals(atual.cpf());
            boolean mudaNascimento = perfil.dataNascimento() != null
                    && !Objects.equals(perfil.dataNascimento(), atual.dataNascimento());
            if (!autor.admin() && ((mudaCpf && atual.cpf() != null)
                    || (mudaNascimento && atual.dataNascimento() != null))) {
                throw ApiException.regra("CPF e data de nascimento so podem ser corrigidos por um administrador");
            }
            if (mudaCpf && tx.get(banco.colecao("cpfs").document(cpf)).get().exists()) {
                throw ApiException.conflito("CPF ja cadastrado");
            }
            Map<String, Object> campos = new HashMap<>();
            campos.put("nome", perfil.nome());
            if (perfil.telefone() != null) {
                campos.put("telefone", perfil.telefone());
            }
            if (mudaCpf) {
                campos.put("cpf", cpf);
                tx.create(banco.colecao("cpfs").document(cpf), Map.of("uid", uid));
                if (atual.cpf() != null) {
                    tx.delete(banco.colecao("cpfs").document(atual.cpf()));
                }
            }
            if (mudaNascimento) {
                campos.put("dataNascimento", perfil.dataNascimento().toString());
            }
            tx.update(ref, campos);
            return null;
        });
        auth.updateUser(new UserRecord.UpdateRequest(uid).setDisplayName(perfil.nome()));
        return buscar(uid);
    }

    public Cliente definirPapel(String uid, Papel papel) throws FirebaseAuthException {
        buscar(uid);
        auth.setCustomUserClaims(uid, Map.of("papel", papel.name()));
        auth.revokeRefreshTokens(uid); // forca novo login para o token carregar o papel
        Banco.aguardar(clientes().document(uid).update("papel", papel.name()));
        return buscar(uid);
    }

    public String linkRedefinicaoSenha(String uid) throws FirebaseAuthException {
        return auth.generatePasswordResetLink(buscar(uid).email());
    }

    public void excluir(String uid) throws FirebaseAuthException {
        Cliente cliente = buscar(uid);
        boolean temIngressoFuturo = Banco.aguardar(banco.colecao("ingressos")
                        .whereEqualTo("clienteId", uid)
                        .whereEqualTo("status", "ATIVO")
                        .get())
                .getDocuments().stream()
                .anyMatch(d -> d.getTimestamp("inicioSessao").compareTo(Timestamp.now()) > 0);
        if (temIngressoFuturo) {
            throw ApiException.conflito("Cancele os ingressos de sessoes futuras antes de excluir a conta");
        }
        auth.deleteUser(uid);
        banco.excluirTudo(clientes().document(uid).collection("notificacoes"));
        if (cliente.cpf() != null) {
            Banco.aguardar(banco.colecao("cpfs").document(cliente.cpf()).delete());
        }
        Banco.aguardar(clientes().document(uid).delete());
    }

    private static String normalizarCpf(String cpf) {
        String digitos = cpf.replaceAll("\\D", "");
        if (!Cpf.valido(digitos)) {
            throw ApiException.invalido("CPF invalido");
        }
        return digitos;
    }
}
