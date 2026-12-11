package com.ifgoiano.cinemafirebase.repository;

import com.ifgoiano.cinemafirebase.config.FirebaseProperties;
import com.google.cloud.storage.BlobId;
import com.google.cloud.storage.BlobInfo;
import com.google.cloud.storage.Storage;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.UUID;

/** Fotos dos filmes no Cloud Storage, em posters/{filmeId}/poster. */
@Repository
@RequiredArgsConstructor
public class FotoRepository {

    private final Storage storage;
    private final FirebaseProperties props;

    /** Envia a imagem e devolve a URL publica, no mesmo formato do SDK cliente do Firebase. */
    public String enviar(String filmeId, byte[] imagem, String tipo) {
        String token = UUID.randomUUID().toString();
        storage.create(BlobInfo.newBuilder(arquivo(filmeId))
                .setContentType(tipo)
                .setMetadata(Map.of("firebaseStorageDownloadTokens", token))
                .build(), imagem);
        return "https://firebasestorage.googleapis.com/v0/b/" + props.storageBucket() + "/o/"
                + URLEncoder.encode(arquivo(filmeId).getName(), StandardCharsets.UTF_8) + "?alt=media&token=" + token;
    }

    public void excluir(String filmeId) {
        storage.delete(arquivo(filmeId));
    }

    private BlobId arquivo(String filmeId) {
        return BlobId.of(props.storageBucket(), "posters/" + filmeId + "/poster");
    }
}
