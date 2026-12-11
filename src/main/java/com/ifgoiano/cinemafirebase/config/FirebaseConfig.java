package com.ifgoiano.cinemafirebase.config;

import com.google.auth.oauth2.AccessToken;
import com.google.auth.oauth2.GoogleCredentials;
import com.google.cloud.firestore.Firestore;
import com.google.cloud.storage.Storage;
import com.google.cloud.storage.StorageOptions;
import com.google.firebase.FirebaseApp;
import com.google.firebase.FirebaseOptions;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.cloud.FirestoreClient;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Date;

/** Inicializa o Admin SDK e expoe os tres servicos usados: Authentication, Firestore e Storage. */
@Configuration
@EnableConfigurationProperties(FirebaseProperties.class)
public class FirebaseConfig {

    @Bean(destroyMethod = "delete")
    FirebaseApp firebaseApp(FirebaseProperties props) throws IOException {
        return FirebaseApp.initializeApp(FirebaseOptions.builder()
                .setCredentials(credenciais(props))
                .setProjectId(props.projectId())
                .build());
    }

    @Bean
    FirebaseAuth firebaseAuth(FirebaseApp app) {
        return FirebaseAuth.getInstance(app);
    }

    @Bean
    Firestore firestore(FirebaseApp app) {
        return FirestoreClient.getFirestore(app);
    }

    @Bean
    Storage cloudStorage(FirebaseProperties props) throws IOException {
        return StorageOptions.newBuilder()
                .setProjectId(props.projectId())
                .setCredentials(credenciais(props))
                .build()
                .getService();
    }

    private GoogleCredentials credenciais(FirebaseProperties props) throws IOException {
        if (props.credenciaisFicticias()) {
            Date futuro = new Date(System.currentTimeMillis() + 86_400_000L);
            return GoogleCredentials.create(new AccessToken("ficticio", futuro));
        }
        Path chave = Path.of(props.credenciais());
        if (!Files.exists(chave)) {
            throw new IllegalStateException("Chave do Firebase nao encontrada em " + chave
                    + ". Gere-a no console (Contas de servico) ou defina FIREBASE_CREDENTIALS.");
        }
        try (InputStream in = new FileInputStream(chave.toFile())) {
            return GoogleCredentials.fromStream(in);
        }
    }
}
