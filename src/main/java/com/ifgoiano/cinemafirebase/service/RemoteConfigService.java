package com.ifgoiano.cinemafirebase.service;

import com.google.firebase.remoteconfig.FirebaseRemoteConfig;
import com.google.firebase.remoteconfig.Parameter;
import com.google.firebase.remoteconfig.ParameterValue;
import com.ifgoiano.cinemafirebase.model.RegrasCinema;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.time.Instant;
import java.util.Map;

@Slf4j
@Service
@RequiredArgsConstructor
public class RemoteConfigService {

    private static final Duration VALIDADE_CACHE = Duration.ofMinutes(1);

    private final FirebaseRemoteConfig remoteConfig;
    private volatile RegrasCinema cache = RegrasCinema.PADRAO;
    private volatile Instant expira = Instant.MIN;

    public synchronized RegrasCinema regras() {
        if (Instant.now().isAfter(expira)) {
            cache = carregar();
            expira = Instant.now().plus(VALIDADE_CACHE);
        }
        return cache;
    }

    private RegrasCinema carregar() {
        try {
            Map<String, Parameter> p = remoteConfig.getTemplate().getParameters();
            RegrasCinema d = RegrasCinema.PADRAO;
            return RegrasCinema.builder()
                    .maxIngressosPorCompra(inteiro(p, "max_ingressos_por_compra", d.maxIngressosPorCompra()))
                    .minutosReserva(inteiro(p, "minutos_reserva", d.minutosReserva()))
                    .horasLimiteCancelamento(inteiro(p, "horas_limite_cancelamento", d.horasLimiteCancelamento()))
                    .descontoMeiaPercentual(inteiro(p, "desconto_meia_percentual", d.descontoMeiaPercentual()))
                    .descontoQuartaPercentual(inteiro(p, "desconto_quarta_percentual", d.descontoQuartaPercentual()))
                    .minutosToleranciaVenda(inteiro(p, "minutos_tolerancia_venda", d.minutosToleranciaVenda()))
                    .minutosCheckinAntecedencia(
                            inteiro(p, "minutos_checkin_antecedencia", d.minutosCheckinAntecedencia()))
                    .minutosLimpezaSala(inteiro(p, "minutos_limpeza_sala", d.minutosLimpezaSala()))
                    .build();
        } catch (Exception e) {
            log.warn("Remote Config indisponivel, usando valores atuais: {}", e.getMessage());
            return cache;
        }
    }

    private int inteiro(Map<String, Parameter> parametros, String nome, int padrao) {
        Parameter parametro = parametros.get(nome);
        if (parametro != null && parametro.getDefaultValue() instanceof ParameterValue.Explicit valor) {
            try {
                return Integer.parseInt(valor.getValue().trim());
            } catch (NumberFormatException e) {
                log.warn("Parametro {} nao e um numero inteiro", nome);
            }
        }
        return padrao;
    }
}
