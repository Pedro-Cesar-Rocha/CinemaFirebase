package com.ifgoiano.cinemafirebase.filme;

import com.google.cloud.Timestamp;
import com.google.cloud.firestore.CollectionReference;
import com.google.cloud.firestore.Query;
import com.google.cloud.storage.BlobId;
import com.google.cloud.storage.BlobInfo;
import com.google.cloud.storage.Storage;
import com.ifgoiano.cinemafirebase.comum.ApiException;
import com.ifgoiano.cinemafirebase.comum.Banco;
import com.ifgoiano.cinemafirebase.config.FirebaseProperties;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

@Service
public class FilmeService {

    private static final Set<String> TIPOS_IMAGEM = Set.of("image/png", "image/jpeg", "image/webp");

    private final Banco banco;
    private final Storage storage;
    private final String bucket;

    public FilmeService(Banco banco, Storage storage, FirebaseProperties props) {
        this.banco = banco;
        this.storage = storage;
        this.bucket = props.storageBucket();
    }

    private CollectionReference filmes() {
        return banco.colecao("filmes");
    }

    public List<Filme> listar(Filme.Status status, String genero, String apos, int limite) {
        Query consulta = filmes();
        if (status != null) {
            consulta = consulta.whereEqualTo("status", status.name());
        }
        if (genero != null) {
            consulta = consulta.whereArrayContains("generos", genero);
        }
        return banco.pagina(consulta, filmes(), apos, limite, Filme.class);
    }

    public Filme buscar(String id) {
        return banco.exigir(filmes().document(id), Filme.class, "Filme");
    }

    public Filme criar(FilmeController.Dados d) {
        var ref = filmes().document();
        Filme filme = new Filme(ref.getId(), d.titulo(), d.sinopse(), d.diretor(), d.duracaoMin(),
                d.classificacao(), d.generos(), d.status(), null, 0, 0, Instant.now());
        banco.salvar(ref, filme);
        return filme;
    }

    public Filme atualizar(String id, FilmeController.Dados d) {
        Filme atual = buscar(id);
        if (atual.duracaoMin() != d.duracaoMin() && temSessaoFutura(id)) {
            throw ApiException.conflito("A duracao nao pode mudar: ha sessoes futuras para este filme");
        }
        if (d.status() == Filme.Status.ENCERRADO && temSessaoFutura(id)) {
            throw ApiException.conflito("Cancele as sessoes futuras antes de encerrar o filme");
        }
        // update() preserva media e total de avaliacoes, mantidos pela Cloud Function
        Banco.aguardar(filmes().document(id).update(Map.of(
                "titulo", d.titulo(), "sinopse", d.sinopse(), "diretor", d.diretor(),
                "duracaoMin", d.duracaoMin(), "classificacao", d.classificacao().name(),
                "generos", d.generos(), "status", d.status().name())));
        return buscar(id);
    }

    public void excluir(String id) {
        buscar(id);
        if (temSessaoFutura(id)) {
            throw ApiException.conflito("Filme com sessoes futuras nao pode ser excluido");
        }
        banco.excluirTudo(filmes().document(id).collection("avaliacoes"));
        storage.list(bucket, Storage.BlobListOption.prefix("posters/" + id + "/"))
                .iterateAll().forEach(blob -> storage.delete(blob.getBlobId()));
        Banco.aguardar(filmes().document(id).delete());
    }

    public Filme salvarPoster(String id, MultipartFile arquivo) throws IOException {
        buscar(id);
        String tipo = arquivo.getContentType();
        if (arquivo.isEmpty() || tipo == null || !TIPOS_IMAGEM.contains(tipo)) {
            throw ApiException.invalido("Envie uma imagem PNG, JPEG ou WEBP");
        }
        // Mesmo formato de URL gerado pelo SDK cliente do Firebase (token de download)
        String token = UUID.randomUUID().toString();
        String caminho = "posters/" + id + "/poster";
        storage.create(BlobInfo.newBuilder(BlobId.of(bucket, caminho))
                .setContentType(tipo)
                .setMetadata(Map.of("firebaseStorageDownloadTokens", token))
                .build(), arquivo.getBytes());
        String url = "https://firebasestorage.googleapis.com/v0/b/" + bucket + "/o/"
                + URLEncoder.encode(caminho, StandardCharsets.UTF_8) + "?alt=media&token=" + token;
        Banco.aguardar(filmes().document(id).update("posterUrl", url));
        return buscar(id);
    }

    private boolean temSessaoFutura(String filmeId) {
        return Banco.aguardar(banco.colecao("sessoes")
                        .whereEqualTo("filmeId", filmeId)
                        .whereGreaterThan("inicio", Timestamp.now())
                        .get())
                .getDocuments().stream()
                .anyMatch(d -> "ABERTA".equals(d.getString("status")));
    }
}
