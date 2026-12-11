package com.ifgoiano.cinemafirebase.model;

/** Conta do Firebase Authentication (nao e um documento do Firestore). */
public record Usuario(String id, String email, boolean admin) {
}
