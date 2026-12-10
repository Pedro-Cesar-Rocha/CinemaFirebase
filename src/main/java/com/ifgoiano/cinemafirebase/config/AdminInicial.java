package com.ifgoiano.cinemafirebase.config;

import com.google.firebase.auth.AuthErrorCode;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseAuthException;
import com.google.firebase.auth.UserRecord;
import com.ifgoiano.cinemafirebase.model.Papel;
import com.ifgoiano.cinemafirebase.repository.ClienteRepository;
import com.ifgoiano.cinemafirebase.security.Usuario;
import com.ifgoiano.cinemafirebase.service.ClienteService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;

import java.util.Map;

/** Cria ou promove o primeiro administrador quando CINEMA_ADMIN_EMAIL esta definido. */
@Slf4j
@Component
@RequiredArgsConstructor
public class AdminInicial implements ApplicationRunner {

    private final FirebaseAuth auth;
    private final ClienteService clienteService;
    private final ClienteRepository clientes;
    @Value("${cinema.admin.email}")
    private final String email;
    @Value("${cinema.admin.senha}")
    private final String senha;

    @Override
    public void run(ApplicationArguments args) throws Exception {
        if (email.isBlank()) {
            return;
        }
        UserRecord usuario;
        try {
            usuario = auth.getUserByEmail(email);
        } catch (FirebaseAuthException e) {
            if (e.getAuthErrorCode() != AuthErrorCode.USER_NOT_FOUND || senha.isBlank()) {
                throw e;
            }
            usuario = auth.createUser(new UserRecord.CreateRequest()
                    .setEmail(email).setPassword(senha).setDisplayName("Administrador"));
        }
        auth.setCustomUserClaims(usuario.getUid(), Map.of("papel", Papel.ADMIN.name()));
        clienteService.obterOuCriar(new Usuario(usuario.getUid(), email, usuario.getDisplayName(), Papel.ADMIN));
        clientes.atualizar(usuario.getUid(), Map.of("papel", Papel.ADMIN.name()));
        log.info("Administrador inicial configurado");
    }
}
