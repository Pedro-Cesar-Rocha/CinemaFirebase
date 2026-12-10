package com.ifgoiano.cinemafirebase.config;

import com.google.firebase.remoteconfig.FirebaseRemoteConfig;
import com.google.firebase.remoteconfig.Parameter;
import com.google.firebase.remoteconfig.ParameterValue;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.time.Instant;
import java.util.Map;

@Service
public class RemoteConfigService {

    private static final Logger log = LoggerFactory.getLogger(RemoteConfigService.class);
    private static final Duration VALIDADE_CACHE = Duration.ofMinutes(1);

    private final FirebaseRemoteConfig remoteConfig;
    private volatile RegrasCinema cache = RegrasCinema.PADRAO;
    private volatile Instant expira = Instant.MIN;

    public RemoteConfigService(FirebaseRemoteConfig remoteConfig) {
        this.remoteConfig = remoteConfig;
    }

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
            return new RegrasCinema(
                    inteiro(p, "max_ingressos_por_compra", d.maxIngressosPorCompra()),
                    inteiro(p, "minutos_reserva", d.minutosReserva()),
                    inteiro(p, "horas_limite_cancelamento", d.horasLimiteCancelamento()),
                    inteiro(p, "desconto_meia_percentual", d.descontoMeiaPercentual()),
                    inteiro(p, "desconto_quarta_percentual", d.descontoQuartaPercentual()),
                    inteiro(p, "minutos_tolerancia_venda", d.minutosToleranciaVenda()),
                    inteiro(p, "minutos_checkin_antecedencia", d.minutosCheckinAntecedencia()),
                    inteiro(p, "minutos_limpeza_sala", d.minutosLimpezaSala()));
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
