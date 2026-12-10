package com.ifgoiano.cinemafirebase;

import com.ifgoiano.cinemafirebase.model.Assento;
import com.ifgoiano.cinemafirebase.model.Cupom;
import com.ifgoiano.cinemafirebase.model.Ingresso;
import com.ifgoiano.cinemafirebase.model.Sala;
import com.ifgoiano.cinemafirebase.service.regra.Agenda;
import com.ifgoiano.cinemafirebase.service.regra.Precificacao;
import com.ifgoiano.cinemafirebase.util.Cpf;
import com.ifgoiano.cinemafirebase.util.Mapeador;
import org.junit.jupiter.api.Test;

import java.time.DayOfWeek;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class RegrasDeNegocioTests {

    private static final Instant AGORA = Instant.parse("2027-01-10T18:00:00Z");

    private long preco(Ingresso.Tipo tipo, DayOfWeek dia, int cupom) {
        return Precificacao.calcular(2000, Sala.Tipo.SALA_3D.getPercentualPreco(), tipo, dia, 50, 50, cupom);
    }

    @Test
    void precoConsideraSalaMeiaQuartaECupom() {
        assertThat(preco(Ingresso.Tipo.INTEIRA, DayOfWeek.MONDAY, 0)).isEqualTo(2500);
        assertThat(preco(Ingresso.Tipo.MEIA, DayOfWeek.MONDAY, 0)).isEqualTo(1250);
        assertThat(preco(Ingresso.Tipo.INTEIRA, DayOfWeek.WEDNESDAY, 0)).isEqualTo(1250);
        assertThat(preco(Ingresso.Tipo.MEIA, DayOfWeek.WEDNESDAY, 0)).as("nao acumulam").isEqualTo(1250);
        assertThat(preco(Ingresso.Tipo.INTEIRA, DayOfWeek.MONDAY, 10)).isEqualTo(2250);
    }

    @Test
    void sessoesNaMesmaSalaNaoPodemSeSobrepor() {
        Instant fim = AGORA.plus(2, ChronoUnit.HOURS);
        assertThat(Agenda.sobrepoe(AGORA, fim, AGORA.plusSeconds(60), fim.plusSeconds(60))).isTrue();
        assertThat(Agenda.sobrepoe(AGORA, fim, fim, fim.plusSeconds(60))).as("encostadas").isFalse();
    }

    @Test
    void reservaVencidaOuDoProprioClienteLiberaOAssento() {
        var reserva = new Assento("A1", Assento.Situacao.RESERVADO, "ana", AGORA.plusSeconds(60), null);
        assertThat(reserva.disponivelPara("ana", AGORA)).isTrue();
        assertThat(reserva.disponivelPara("bia", AGORA)).isFalse();
        assertThat(reserva.disponivelPara("bia", AGORA.plusSeconds(61))).isTrue();
        var venda = new Assento("A1", Assento.Situacao.VENDIDO, "ana", null, "i1");
        assertThat(venda.disponivelPara("ana", AGORA)).isFalse();
    }

    @Test
    void cupomRespeitaValidadeELimite() {
        Instant amanha = AGORA.plus(1, ChronoUnit.DAYS);
        assertThat(new Cupom("X", 10, amanha, 2, 1, true).utilizavel(AGORA)).isTrue();
        assertThat(new Cupom("X", 10, amanha, 2, 2, true).utilizavel(AGORA)).isFalse();
        assertThat(new Cupom("X", 10, amanha, 2, 0, false).utilizavel(AGORA)).isFalse();
        assertThat(new Cupom("X", 10, AGORA, 2, 0, true).utilizavel(AGORA)).isFalse();
    }

    @Test
    void validaCpf() {
        assertThat(Cpf.valido("52998224725")).isTrue();
        assertThat(Cpf.valido("52998224724")).isFalse();
        assertThat(Cpf.valido("11111111111")).isFalse();
    }

    @Test
    void mapeadorConverteIdaEVolta() {
        var sala = new Sala("s1", "Sala 1", Sala.Tipo.IMAX, 2, 3, List.of("A1"), true, 4);
        var dados = Mapeador.paraMapa(sala);
        assertThat(dados).doesNotContainKey("id").containsEntry("tipo", "IMAX");
        assertThat(Mapeador.deMapa(Sala.class, "s1", dados)).isEqualTo(sala);
        assertThat(sala.assentos()).containsExactly("A1", "A2", "A3", "B1", "B2", "B3");
    }
}
