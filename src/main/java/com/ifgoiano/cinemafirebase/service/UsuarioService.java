package com.ifgoiano.cinemafirebase.service;

import com.ifgoiano.cinemafirebase.exception.ApiException;
import com.ifgoiano.cinemafirebase.model.Usuario;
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
}
