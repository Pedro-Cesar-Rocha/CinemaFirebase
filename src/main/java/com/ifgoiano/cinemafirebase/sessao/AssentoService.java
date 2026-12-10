package com.ifgoiano.cinemafirebase.sessao;

import com.google.cloud.firestore.ListenerRegistration;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;
import com.ifgoiano.cinemafirebase.comum.ApiException;
import com.ifgoiano.cinemafirebase.comum.Banco;
import com.ifgoiano.cinemafirebase.comum.Mapeador;
import com.ifgoiano.cinemafirebase.config.RemoteConfigService;
import com.ifgoiano.cinemafirebase.sala.Sala;
import com.ifgoiano.cinemafirebase.seguranca.Usuario;
import org.springframework.stereotype.Service;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.io.IOException;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;

@Service
public class AssentoService {

    public record Mapa(String sessaoId, List<String> livres, List<String> reservados, List<String> vendidos,
            List<String> pcd) {
    }

    public record Ocupacao(String sessaoId, long vendidos, long reservados, long livres, String fonte) {
    }

    private final Banco banco;
    private final FirebaseDatabase realtime;
    private final RemoteConfigService config;

    public AssentoService(Banco banco, FirebaseDatabase realtime, RemoteConfigService config) {
        this.banco = banco;
        this.realtime = realtime;
        this.config = config;
    }

    public Mapa mapa(String sessaoId) {
        Sessao sessao = banco.exigir(banco.colecao("sessoes").document(sessaoId), Sessao.class, "Sessao");
        Sala sala = banco.exigir(banco.colecao("salas").document(sessao.salaId()), Sala.class, "Sala");
        Instant agora = Instant.now();
        List<String> livres = new ArrayList<>(sala.assentos());
        List<String> reservados = new ArrayList<>();
        List<String> vendidos = new ArrayList<>();
        var ocupados = banco.listar(banco.colecao("sessoes").document(sessaoId).collection("assentos"),
                Assento.class);
        for (Assento a : ocupados) {
            if (a.ocupado(agora)) {
                (a.status() == Assento.Situacao.VENDIDO ? vendidos : reservados).add(a.id());
                livres.remove(a.id());
            }
        }
        return new Mapa(sessaoId, livres, reservados, vendidos, sala.assentosPcd());
    }

    public SessaoController.Reserva reservar(String sessaoId, List<String> codigos, Usuario usuario) {
        var regras = config.regras();
        if (codigos.size() > regras.maxIngressosPorCompra() || new HashSet<>(codigos).size() != codigos.size()) {
            throw ApiException.regra("Escolha ate " + regras.maxIngressosPorCompra() + " assentos, sem repetir");
        }
        var sessaoRef = banco.colecao("sessoes").document(sessaoId);
        return banco.transacao(tx -> {
            Sessao sessao = Banco.exigir(tx.get(sessaoRef).get(), Sessao.class, "Sessao");
            Sala sala = Banco.exigir(tx.get(banco.colecao("salas").document(sessao.salaId())).get(), Sala.class, "Sala");
            if (sessao.status() != Sessao.Status.ABERTA || !sessao.inicio().isAfter(Instant.now())) {
                throw ApiException.regra("Sessao indisponivel para reserva");
            }
            if (!sala.assentos().containsAll(codigos)) {
                throw ApiException.invalido("Assento inexistente nesta sala");
            }
            var refs = codigos.stream().map(c -> sessaoRef.collection("assentos").document(c)).toList();
            Instant agora = Instant.now();
            for (var ref : refs) {
                var existente = Banco.ler(tx.get(ref).get(), Assento.class);
                if (existente.isPresent() && !existente.get().disponivelPara(usuario.uid(), agora)) {
                    throw ApiException.conflito("Assento " + ref.getId() + " ja esta ocupado");
                }
            }
            Instant expira = agora.plus(Duration.ofMinutes(regras.minutosReserva()));
            for (var ref : refs) {
                tx.set(ref, Mapeador.paraMapa(
                        new Assento(ref.getId(), Assento.Situacao.RESERVADO, usuario.uid(), expira, null)));
            }
            return new SessaoController.Reserva(sessaoId, codigos, expira);
        });
    }

    public void liberar(String sessaoId, Usuario usuario) {
        banco.excluirTudo(banco.colecao("sessoes").document(sessaoId).collection("assentos")
                .whereEqualTo("clienteId", usuario.uid())
                .whereEqualTo("status", Assento.Situacao.RESERVADO.name()));
    }

    public SseEmitter acompanhar(String sessaoId) {
        banco.exigir(banco.colecao("sessoes").document(sessaoId), Sessao.class, "Sessao");
        SseEmitter emitter = new SseEmitter(Duration.ofMinutes(10).toMillis());
        ListenerRegistration listener = banco.colecao("sessoes").document(sessaoId).collection("assentos")
                .addSnapshotListener((snapshot, erro) -> {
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

    public Ocupacao ocupacao(String sessaoId) {
        Sessao sessao = banco.exigir(banco.colecao("sessoes").document(sessaoId), Sessao.class, "Sessao");
        CompletableFuture<DataSnapshot> futuro = new CompletableFuture<>();
        realtime.getReference("ocupacao").child(sessaoId).addListenerForSingleValueEvent(new ValueEventListener() {
            @Override
            public void onDataChange(DataSnapshot snapshot) {
                futuro.complete(snapshot);
            }

            @Override
            public void onCancelled(DatabaseError error) {
                futuro.completeExceptionally(error.toException());
            }
        });
        try {
            DataSnapshot no = futuro.get(5, TimeUnit.SECONDS);
            if (no.exists()) {
                return new Ocupacao(sessaoId, numero(no, "vendidos"), numero(no, "reservados"),
                        numero(no, "livres"), "realtime-database");
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        } catch (Exception e) {
            // Sem Realtime Database ou Cloud Function: calcula direto do Firestore
        }
        Mapa mapa = mapa(sessaoId);
        return new Ocupacao(sessaoId, mapa.vendidos().size(), mapa.reservados().size(),
                sessao.capacidade() - mapa.vendidos().size() - mapa.reservados().size(), "firestore");
    }

    private static long numero(DataSnapshot no, String campo) {
        Object valor = no.child(campo).getValue();
        return valor instanceof Number n ? n.longValue() : 0;
    }
}
