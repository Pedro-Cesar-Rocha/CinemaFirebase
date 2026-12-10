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
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.messaging.FirebaseMessaging;
import com.google.firebase.remoteconfig.FirebaseRemoteConfig;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Date;

/** Inicializa o Admin SDK e expoe cada servico do Firebase como bean. */
@Configuration
@EnableConfigurationProperties(FirebaseProperties.class)
public class FirebaseConfig {

    @Bean(destroyMethod = "delete")
    FirebaseApp firebaseApp(FirebaseProperties props) throws IOException {
        FirebaseOptions options = FirebaseOptions.builder()
                .setCredentials(credenciais(props))
                .setProjectId(props.projectId())
                .setDatabaseUrl(props.databaseUrl())
                .setStorageBucket(props.storageBucket())
                .build();
        return FirebaseApp.initializeApp(options);
    }

    private GoogleCredentials credenciais(FirebaseProperties props) throws IOException {
        if (props.credenciaisFicticias()) {
            Date futuro = new Date(System.currentTimeMillis() + 86_400_000L);
            return GoogleCredentials.create(new AccessToken("ficticio", futuro));
        }
        Path chave = Path.of(props.credenciais());
        if (Files.exists(chave)) {
            try (InputStream in = new FileInputStream(chave.toFile())) {
                return GoogleCredentials.fromStream(in);
            }
        }
        try {
            return GoogleCredentials.getApplicationDefault();
        } catch (IOException e) {
            throw new IllegalStateException("Chave do Firebase nao encontrada em " + chave
                    + ". Gere-a no console (Contas de servico) ou defina FIREBASE_CREDENTIALS.", e);
        }
    }

    @Bean
    Firestore firestore(FirebaseApp app) {
        return FirestoreClient.getFirestore(app);
    }

    @Bean
    FirebaseAuth firebaseAuth(FirebaseApp app) {
        return FirebaseAuth.getInstance(app);
    }

    @Bean
    FirebaseDatabase firebaseDatabase(FirebaseApp app) {
        return FirebaseDatabase.getInstance(app);
    }

    @Bean
    FirebaseMessaging firebaseMessaging(FirebaseApp app) {
        return FirebaseMessaging.getInstance(app);
    }

    @Bean
    FirebaseRemoteConfig firebaseRemoteConfig(FirebaseApp app) {
        return FirebaseRemoteConfig.getInstance(app);
    }

    @Bean
    Storage cloudStorage(FirebaseProperties props) throws IOException {
        return StorageOptions.newBuilder()
                .setProjectId(props.projectId())
                .setCredentials(credenciais(props))
                .build()
                .getService();
    }
}
