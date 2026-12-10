package com.ifgoiano.cinemafirebase.repository;

import com.google.cloud.Timestamp;
import com.google.cloud.firestore.DocumentSnapshot;
import com.google.cloud.firestore.Query;
import com.google.cloud.firestore.Transaction;
import com.ifgoiano.cinemafirebase.model.Ingresso;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.concurrent.ExecutionException;

@Repository
public class IngressoRepository extends FirestoreRepository<Ingresso> {

    public IngressoRepository(Banco banco) {
        super(banco, "ingressos", Ingresso.class, "Ingresso");
    }

    public List<Ingresso> listar(String clienteId, String sessaoId) {
        Query consulta = colecao();
        if (clienteId != null) {
            consulta = consulta.whereEqualTo("clienteId", clienteId).orderBy("criadoEm", Query.Direction.DESCENDING);
        } else if (sessaoId != null) {
            consulta = consulta.whereEqualTo("sessaoId", sessaoId);
        }
        return listar(consulta.limit(200)).stream()
                .filter(i -> sessaoId == null || i.sessaoId().equals(sessaoId))
                .toList();
    }

    public List<Ingresso> ativosDaSessao(String sessaoId) {
        return listar(colecao().whereEqualTo("sessaoId", sessaoId)
                .whereEqualTo("status", Ingresso.Status.ATIVO.name()));
    }

    public Optional<String> idPorCodigo(String codigo) {
        return Banco.aguardar(colecao().whereEqualTo("codigo", codigo).limit(1).get())
                .getDocuments().stream().findFirst()
                .map(DocumentSnapshot::getId);
    }

    /** Existe ingresso validado deste cliente para o filme? */
    public boolean assistiu(String clienteId, String filmeId) {
        return !Banco.aguardar(colecao()
                .whereEqualTo("clienteId", clienteId)
                .whereEqualTo("filmeId", filmeId)
                .whereEqualTo("status", Ingresso.Status.UTILIZADO.name())
                .limit(1).get()).isEmpty();
    }

    public boolean temFuturoAtivo(String clienteId) {
        return Banco.aguardar(colecao()
                        .whereEqualTo("clienteId", clienteId)
                        .whereEqualTo("status", Ingresso.Status.ATIVO.name())
                        .get())
                .getDocuments().stream()
                .anyMatch(d -> d.getTimestamp("inicioSessao").compareTo(Timestamp.now()) > 0);
    }

    public boolean existeDaSessao(Transaction tx, String sessaoId) throws InterruptedException, ExecutionException {
        return !tx.get(colecao().whereEqualTo("sessaoId", sessaoId).limit(1)).get().isEmpty();
    }
}
