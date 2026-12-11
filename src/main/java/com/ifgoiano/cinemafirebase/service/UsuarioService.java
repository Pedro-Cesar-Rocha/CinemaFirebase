package com.ifgoiano.cinemafirebase.service;

import com.ifgoiano.cinemafirebase.exception.ApiException;
import com.ifgoiano.cinemafirebase.model.Usuario;
import com.ifgoiano.cinemafirebase.repository.ClienteRepository;
import com.ifgoiano.cinemafirebase.repository.IngressoRepository;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseAuthException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class UsuarioService {

    private final FirebaseAuth auth;
    private final ClienteRepository clientes;
    private final IngressoRepository ingressos;

    public List<Usuario> listar() throws FirebaseAuthException {
        List<Usuario> usuarios = new ArrayList<>();
        for (var u : auth.listUsers(null).iterateAll()) {
            usuarios.add(new Usuario(u.getUid(), u.getEmail(), "ADMIN".equals(u.getCustomClaims().get("papel"))));
        }
        return usuarios;
    }

    public void definirAdmin(String uid, boolean admin, String quemPediu) throws FirebaseAuthException {
        // Assim sempre sobra pelo menos um administrador
        if (uid.equals(quemPediu)) {
            throw ApiException.invalido("Voce nao pode alterar o proprio papel");
        }
        auth.setCustomUserClaims(uid, admin ? Map.of("papel", "ADMIN") : Map.of());
        if (!admin) {
            // Derruba o login atual para a perda do acesso valer na hora
            auth.revokeRefreshTokens(uid);
        }
    }

    /** O usuario exclui a propria conta. O ultimo administrador nao pode sair. */
    public void excluirPropria(String uid) throws FirebaseAuthException {
        List<String> admins = listar().stream().filter(Usuario::admin).map(Usuario::id).toList();
        if (admins.equals(List.of(uid))) {
            throw ApiException.conflito("Voce e o unico administrador. Torne outra conta administradora antes");
        }
        excluir(uid);
    }

    /** Um administrador exclui a conta de outra pessoa. */
    public void excluirOutra(String uid, String quemPediu) throws FirebaseAuthException {
        if (uid.equals(quemPediu)) {
            throw ApiException.invalido("Para excluir a sua conta use o botao Excluir minha conta");
        }
        excluir(uid);
    }

    /** Apaga os ingressos (liberando os assentos), o cadastro de cliente e por fim o login. */
    private void excluir(String uid) throws FirebaseAuthException {
        ingressos.listarPor("clienteId", uid).forEach(ingresso -> ingressos.excluir(ingresso.id()));
        clientes.excluir(uid);
        auth.deleteUser(uid);
    }
}
