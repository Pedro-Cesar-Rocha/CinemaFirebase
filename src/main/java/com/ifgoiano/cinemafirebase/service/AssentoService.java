package com.ifgoiano.cinemafirebase.service;

import com.google.cloud.firestore.ListenerRegistration;
import com.google.firebase.database.DataSnapshot;
import com.ifgoiano.cinemafirebase.dto.response.MapaAssentosResponse;
import com.ifgoiano.cinemafirebase.dto.response.OcupacaoResponse;
import com.ifgoiano.cinemafirebase.dto.response.ReservaResponse;
import com.ifgoiano.cinemafirebase.exception.ApiException;
import com.ifgoiano.cinemafirebase.model.Assento;
import com.ifgoiano.cinemafirebase.model.Sala;
import com.ifgoiano.cinemafirebase.model.Sessao;
import com.ifgoiano.cinemafirebase.repository.AssentoRepository;
import com.ifgoiano.cinemafirebase.repository.Banco;
import com.ifgoiano.cinemafirebase.repository.OcupacaoRepository;
import com.ifgoiano.cinemafirebase.repository.SalaRepository;
import com.ifgoiano.cinemafirebase.repository.SessaoRepository;
import com.ifgoiano.cinemafirebase.security.Usuario;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.io.IOException;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class AssentoService {

    private final Banco banco;
    private final SessaoRepository sessoes;
    private final SalaRepository salas;
    private final AssentoRepository assentos;
    private final OcupacaoRepository ocupacoes;
    private final RemoteConfigService config;

    public MapaAssentosResponse mapa(String sessaoId) {
        Sessao sessao = sessoes.buscar(sessaoId);
        Sala sala = salas.buscar(sessao.salaId());
        Instant agora = Instant.now();
        List<String> livres = new ArrayList<>(sala.assentos());
        List<String> reservados = new ArrayList<>();
        List<String> vendidos = new ArrayList<>();
        for (Assento a : assentos.listar(sessaoId)) {
            if (a.ocupado(agora)) {
                (a.status() == Assento.Situacao.VENDIDO ? vendidos : reservados).add(a.id());
                livres.remove(a.id());
            }
        }
        return new MapaAssentosResponse(sessaoId, livres, reservados, vendidos, sala.assentosPcd());
    }

    public ReservaResponse reservar(String sessaoId, List<String> codigos, Usuario usuario) {
        var regras = config.regras();
        if (codigos.size() > regras.maxIngressosPorCompra() || new HashSet<>(codigos).size() != codigos.size()) {
            throw ApiException.regra("Escolha ate " + regras.maxIngressosPorCompra() + " assentos, sem repetir");
        }
        return banco.transacao(tx -> {
            Sessao sessao = sessoes.buscar(tx, sessaoId);
            Sala sala = salas.buscar(tx, sessao.salaId());
            if (sessao.status() != Sessao.Status.ABERTA || !sessao.inicio().isAfter(Instant.now())) {
                throw ApiException.regra("Sessao indisponivel para reserva");
            }
            if (!sala.assentos().containsAll(codigos)) {
                throw ApiException.invalido("Assento inexistente nesta sala");
            }
            Instant agora = Instant.now();
            for (String codigo : codigos) {
                var existente = assentos.procurar(tx, sessaoId, codigo);
                if (existente.isPresent() && !existente.get().disponivelPara(usuario.uid(), agora)) {
                    throw ApiException.conflito("Assento " + codigo + " ja esta ocupado");
                }
            }
            Instant expira = agora.plus(Duration.ofMinutes(regras.minutosReserva()));
            for (String codigo : codigos) {
                assentos.salvar(tx, sessaoId, Assento.builder()
                        .id(codigo)
                        .status(Assento.Situacao.RESERVADO)
                        .clienteId(usuario.uid())
                        .expiraEm(expira)
                        .build());
            }
            return new ReservaResponse(sessaoId, codigos, expira);
        });
    }

    public void liberar(String sessaoId, Usuario usuario) {
        assentos.excluirReservas(sessaoId, usuario.uid());
    }

    public SseEmitter acompanhar(String sessaoId) {
        sessoes.buscar(sessaoId);
        SseEmitter emitter = new SseEmitter(Duration.ofMinutes(10).toMillis());
        ListenerRegistration listener = assentos.ouvir(sessaoId, (snapshot, erro) -> {
            if (erro != null) {
                emitter.completeWithError(erro);
                return;
            }
            var ocupados = snapshot.getDocuments().stream()
                    .map(d -> Map.of("assento", d.getId(), "status", d.getString("status")))
                    .toList();
            try {
                emitter.send(SseEmitter.event().name("assentos").data(ocupados));
            } catch (IOException | IllegalStateException e) {
                emitter.completeWithError(e);
            }
        });
        emitter.onCompletion(listener::remove);
        emitter.onTimeout(emitter::complete);
        emitter.onError(e -> listener.remove());
        return emitter;
    }

    public OcupacaoResponse ocupacao(String sessaoId) {
        Sessao sessao = sessoes.buscar(sessaoId);
        return ocupacoes.buscar(sessaoId)
                .map(no -> new OcupacaoResponse(sessaoId, numero(no, "vendidos"), numero(no, "reservados"),
                        numero(no, "livres"), "realtime-database"))
                .orElseGet(() -> {
                    MapaAssentosResponse mapa = mapa(sessaoId);
                    return new OcupacaoResponse(sessaoId, mapa.vendidos().size(), mapa.reservados().size(),
                            sessao.capacidade() - mapa.vendidos().size() - mapa.reservados().size(), "firestore");
                });
    }

    private static long numero(DataSnapshot no, String campo) {
        Object valor = no.child(campo).getValue();
        return valor instanceof Number n ? n.longValue() : 0;
    }
}
