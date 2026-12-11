package com.ifgoiano.cinemafirebase.config;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseAuthException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;

import java.util.Map;

/**
 * Se CINEMA_ADMIN_EMAIL estiver definido, marca essa conta como administradora (custom claim).
 * A marca fica salva no Firebase Authentication: basta definir a variavel uma vez.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class AdminInicial implements ApplicationRunner {

    private final FirebaseAuth auth;

    @Value("${cinema.admin.email}")
    private final String email;

    @Override
    public void run(ApplicationArguments args) {
        if (email.isBlank()) {
            return;
        }
        try {
            auth.setCustomUserClaims(auth.getUserByEmail(email).getUid(), Map.of("papel", "ADMIN"));
            log.info("Administrador configurado");
        } catch (FirebaseAuthException e) {
            log.warn("Administrador nao configurado: crie a conta antes ({})", e.getMessage());
        }
    }
}
