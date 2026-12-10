package com.ifgoiano.cinemafirebase.cliente;

import com.google.firebase.auth.AuthErrorCode;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseAuthException;
import com.google.firebase.auth.UserRecord;
import com.ifgoiano.cinemafirebase.comum.Banco;
import com.ifgoiano.cinemafirebase.seguranca.Papel;
import com.ifgoiano.cinemafirebase.seguranca.Usuario;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;

import java.util.Map;

/** Cria ou promove o primeiro administrador quando CINEMA_ADMIN_EMAIL esta definido. */
@Component
class AdminInicial implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(AdminInicial.class);

    private final FirebaseAuth auth;
    private final ClienteService clientes;
    private final Banco banco;
    private final String email;
    private final String senha;

    AdminInicial(FirebaseAuth auth, ClienteService clientes, Banco banco,
            @Value("${cinema.admin.email}") String email, @Value("${cinema.admin.senha}") String senha) {
        this.auth = auth;
        this.clientes = clientes;
        this.banco = banco;
        this.email = email;
        this.senha = senha;
    }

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
        clientes.obterOuCriar(new Usuario(usuario.getUid(), email, usuario.getDisplayName(), Papel.ADMIN));
        Banco.aguardar(banco.colecao("clientes").document(usuario.getUid()).update("papel", Papel.ADMIN.name()));
        log.info("Administrador inicial configurado");
    }
}
