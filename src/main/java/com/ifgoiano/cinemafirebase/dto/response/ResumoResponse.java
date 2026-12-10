package com.ifgoiano.cinemafirebase.dto.response;

import lombok.Builder;

@Builder
public record ResumoResponse(long filmes, long salas, long sessoes, long clientes, long ingressosValidos,
        long receitaIngressosCentavos, long pedidosValidos, long receitaBombonierecentavos) {
}
