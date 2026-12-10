package com.ifgoiano.cinemafirebase.repository;

import com.google.cloud.firestore.AggregateField;
import com.google.cloud.firestore.AggregateQuerySnapshot;
import com.google.cloud.firestore.Query;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Map;

@Repository
@RequiredArgsConstructor
public class RelatorioRepository {

    public record Totais(long quantidade, long soma) {
    }

    private final Banco banco;

    public long contar(String colecao) {
        return Banco.aguardar(banco.colecao(colecao).count().get()).getCount();
    }

    /** Consulta de agregacao: o servidor soma e conta sem baixar os documentos. */
    public Totais totalizar(String colecao, List<String> status, String campoSomado) {
        var soma = AggregateField.sum(campoSomado);
        AggregateQuerySnapshot resultado = Banco.aguardar(banco.colecao(colecao)
                .whereIn("status", status)
                .aggregate(AggregateField.count(), soma)
                .get());
        Object valor = resultado.get(soma);
        return new Totais(resultado.getCount(), valor instanceof Number n ? n.longValue() : 0);
    }

    /** Trilha gravada pelas Cloud Functions. */
    public List<Map<String, Object>> auditoria() {
        return Banco.aguardar(banco.colecao("auditoria")
                        .orderBy("criadoEm", Query.Direction.DESCENDING).limit(50).get())
                .getDocuments().stream()
                .map(d -> d.getData())
                .toList();
    }
}
