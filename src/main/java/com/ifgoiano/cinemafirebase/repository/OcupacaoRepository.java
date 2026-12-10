package com.ifgoiano.cinemafirebase.repository;

import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

import java.util.Optional;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;

/** Contadores publicados no Realtime Database pela Cloud Function. */
@Repository
@RequiredArgsConstructor
public class OcupacaoRepository {

    private final FirebaseDatabase realtime;

    /** Vazio quando o no nao existe ou o Realtime Database nao responde. */
    public Optional<DataSnapshot> buscar(String sessaoId) {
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
            return Optional.of(futuro.get(5, TimeUnit.SECONDS)).filter(DataSnapshot::exists);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        } catch (Exception e) {
            // Sem Realtime Database ou Cloud Function: quem chama calcula direto do Firestore
        }
        return Optional.empty();
    }
}
