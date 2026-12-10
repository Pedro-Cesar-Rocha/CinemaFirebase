package com.ifgoiano.cinemafirebase.service;

import com.google.cloud.Timestamp;
import com.ifgoiano.cinemafirebase.dto.response.ResumoResponse;
import com.ifgoiano.cinemafirebase.repository.RelatorioRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class RelatorioService {

    private final RelatorioRepository relatorios;

    public ResumoResponse resumo() {
        var ingressos = relatorios.totalizar("ingressos", List.of("ATIVO", "UTILIZADO"), "valorCentavos");
        var pedidos = relatorios.totalizar("pedidos", List.of("PENDENTE", "ENTREGUE"), "totalCentavos");
        return ResumoResponse.builder()
                .filmes(relatorios.contar("filmes"))
                .salas(relatorios.contar("salas"))
                .sessoes(relatorios.contar("sessoes"))
                .clientes(relatorios.contar("clientes"))
                .ingressosValidos(ingressos.quantidade())
                .receitaIngressosCentavos(ingressos.soma())
                .pedidosValidos(pedidos.quantidade())
                .receitaBombonierecentavos(pedidos.soma())
                .build();
    }

    public List<Map<String, Object>> auditoria() {
        return relatorios.auditoria().stream()
                .map(dados -> {
                    if (dados.get("criadoEm") instanceof Timestamp t) {
                        dados.put("criadoEm", t.toString());
                    }
                    return dados;
                })
                .toList();
    }
}
