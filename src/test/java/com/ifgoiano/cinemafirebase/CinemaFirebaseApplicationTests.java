package com.ifgoiano.cinemafirebase;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;

/** Sobe o contexto com credenciais ficticias: nao acessa o Firebase. */
@SpringBootTest(properties = "cinema.firebase.credenciais-ficticias=true")
class CinemaFirebaseApplicationTests {

    @Test
    void contextLoads() {
    }

}
