package com.ifgoiano.cinemafirebase.repository;

import com.google.cloud.Timestamp;
import com.google.cloud.firestore.FieldValue;
import com.google.cloud.firestore.Query;
import com.google.cloud.firestore.Transaction;
import com.ifgoiano.cinemafirebase.model.Sessao;
import com.ifgoiano.cinemafirebase.util.Mapeador;
import org.springframework.stereotype.Repository;

import java.time.Instant;
import java.util.List;
import java.util.concurrent.ExecutionException;

@Repository
public class SessaoRepository extends FirestoreRepository<Sessao> {

    public SessaoRepository(Banco banco) {
        super(banco, "sessoes", Sessao.class, "Sessao");
    }

    /** O filtro por sala junto com o de filme e aplicado em memoria, para nao exigir outro indice. */
    public List<Sessao> listar(String filmeId, String salaId, Instant de, Instant ate) {
        Query consulta = colecao();
        if (filmeId != null) {
            consulta = consulta.whereEqualTo("filmeId", filmeId);
        } else if (salaId != null) {
            consulta = consulta.whereEqualTo("salaId", salaId);
        }
        if (de != null) {
            consulta = consulta.whereGreaterThanOrEqualTo("inicio", Mapeador.paraFirestore(de))
                    .whereLessThan("inicio", Mapeador.paraFirestore(ate));
        }
        return listar(consulta.orderBy("inicio").limit(200)).stream()
                .filter(s -> salaId == null || s.salaId().equals(salaId))
                .toList();
    }

    public List<Sessao> daSalaEntre(Transaction tx, String salaId, Instant de, Instant ate)
            throws InterruptedException, ExecutionException {
        Query consulta = colecao()
                .whereEqualTo("salaId", salaId)
                .whereGreaterThanOrEqualTo("inicio", Mapeador.paraFirestore(de))
                .whereLessThan("inicio", Mapeador.paraFirestore(ate));
        return tx.get(consulta).get().getDocuments().stream()
                .map(d -> Mapeador.deMapa(Sessao.class, d.getId(), d.getData()))
                .toList();
    }

    public boolean temFuturaDoFilme(String filmeId) {
        return temFutura("filmeId", filmeId);
    }

    public boolean temFuturaDaSala(String salaId) {
        return temFutura("salaId", salaId);
    }

    private boolean temFutura(String campo, String valor) {
        return Banco.aguardar(colecao().whereEqualTo(campo, valor).whereGreaterThan("inicio", Timestamp.now()).get())
                .getDocuments().stream()
                .anyMatch(d -> Sessao.Status.ABERTA.name().equals(d.getString("status")));
    }

    public void somarAssentosVendidos(Transaction tx, String id, long quantidade) {
        tx.update(ref(id), "assentosVendidos", FieldValue.increment(quantidade));
    }
}
