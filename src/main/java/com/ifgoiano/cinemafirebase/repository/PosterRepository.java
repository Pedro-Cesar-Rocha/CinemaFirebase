package com.ifgoiano.cinemafirebase.repository;

import com.google.cloud.storage.BlobId;
import com.google.cloud.storage.BlobInfo;
import com.google.cloud.storage.Storage;
import com.ifgoiano.cinemafirebase.config.FirebaseProperties;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.UUID;

/** Posteres no Cloud Storage, em posters/{filmeId}/poster. */
@Repository
@RequiredArgsConstructor
public class PosterRepository {

    private final Storage storage;
    private final FirebaseProperties props;

    /** Envia a imagem e devolve a URL no mesmo formato gerado pelo SDK cliente do Firebase. */
    public String enviar(String filmeId, byte[] imagem, String tipo) {
        String bucket = props.storageBucket();
        String token = UUID.randomUUID().toString();
        String caminho = "posters/" + filmeId + "/poster";
        storage.create(BlobInfo.newBuilder(BlobId.of(bucket, caminho))
                .setContentType(tipo)
                .setMetadata(Map.of("firebaseStorageDownloadTokens", token))
                .build(), imagem);
        return "https://firebasestorage.googleapis.com/v0/b/" + bucket + "/o/"
                + URLEncoder.encode(caminho, StandardCharsets.UTF_8) + "?alt=media&token=" + token;
    }

    public void excluirDoFilme(String filmeId) {
        storage.list(props.storageBucket(), Storage.BlobListOption.prefix("posters/" + filmeId + "/"))
                .iterateAll().forEach(blob -> storage.delete(blob.getBlobId()));
    }
}
