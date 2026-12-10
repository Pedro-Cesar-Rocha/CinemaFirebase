package com.ifgoiano.cinemafirebase.relatorio;

import com.google.cloud.Timestamp;
import com.google.cloud.firestore.AggregateField;
import com.google.cloud.firestore.AggregateQuerySnapshot;
import com.google.cloud.firestore.Query;
import com.ifgoiano.cinemafirebase.comum.Banco;
import com.ifgoiano.cinemafirebase.config.RegrasCinema;
import com.ifgoiano.cinemafirebase.config.RemoteConfigService;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

@RestController
public class RelatorioController {

    public record Resumo(long filmes, long salas, long sessoes, long clientes, long ingressosValidos,
            long receitaIngressosCentavos, long pedidosValidos, long receitaBombonierecentavos) {
    }

    private final Banco banco;
    private final RemoteConfigService config;

    public RelatorioController(Banco banco, RemoteConfigService config) {
        this.banco = banco;
        this.config = config;
    }

    /** Usa consultas de agregacao: o servidor soma e conta sem baixar os documentos. */
    @GetMapping("/api/relatorios/resumo")
    @PreAuthorize("hasRole('ADMIN')")
    Resumo resumo() {
        var ingressos = banco.colecao("ingressos").whereIn("status", List.of("ATIVO", "UTILIZADO"));
        var pedidos = banco.colecao("pedidos").whereIn("status", List.of("PENDENTE", "ENTREGUE"));
        var somaIngressos = AggregateField.sum("valorCentavos");
        var somaPedidos = AggregateField.sum("totalCentavos");
        AggregateQuerySnapshot ai = Banco.aguardar(ingressos.aggregate(AggregateField.count(), somaIngressos).get());
        AggregateQuerySnapshot ap = Banco.aguardar(pedidos.aggregate(AggregateField.count(), somaPedidos).get());
        return new Resumo(contar(banco.colecao("filmes")), contar(banco.colecao("salas")),
                contar(banco.colecao("sessoes")), contar(banco.colecao("clientes")),
                ai.getCount(), numero(ai.get(somaIngressos)), ap.getCount(), numero(ap.get(somaPedidos)));
    }

    /** Trilha gravada pelas Cloud Functions. */
    @GetMapping("/api/relatorios/auditoria")
    @PreAuthorize("hasRole('ADMIN')")
    List<Map<String, Object>> auditoria() {
        return Banco.aguardar(banco.colecao("auditoria")
                        .orderBy("criadoEm", Query.Direction.DESCENDING).limit(50).get())
                .getDocuments().stream()
                .map(d -> {
                    Map<String, Object> dados = d.getData();
                    if (dados.get("criadoEm") instanceof Timestamp t) {
                        dados.put("criadoEm", t.toString());
                    }
                    return dados;
                })
                .toList();
    }

    @GetMapping("/api/config")
    RegrasCinema regras() {
        return config.regras();
    }

    private static long contar(Query consulta) {
        return Banco.aguardar(consulta.count().get()).getCount();
    }

    private static long numero(Object valor) {
        return valor instanceof Number n ? n.longValue() : 0;
    }
}
