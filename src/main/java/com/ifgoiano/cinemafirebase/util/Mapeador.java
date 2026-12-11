package com.ifgoiano.cinemafirebase.util;

import com.google.cloud.Timestamp;

import java.lang.reflect.RecordComponent;
import java.time.Instant;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.Map;

/** Converte records Java em documentos do Firestore e vice-versa. O campo "id" e o ID do documento. */
public final class Mapeador {

    private Mapeador() {
    }

    public static Map<String, Object> paraMapa(Record registro) {
        Map<String, Object> mapa = new LinkedHashMap<>();
        for (RecordComponent c : registro.getClass().getRecordComponents()) {
            if (c.getName().equals("id")) {
                continue;
            }
            try {
                Object valor = c.getAccessor().invoke(registro);
                if (valor instanceof Instant i) {
                    valor = Timestamp.ofTimeSecondsAndNanos(i.getEpochSecond(), i.getNano());
                }
                mapa.put(c.getName(), valor);
            } catch (ReflectiveOperationException e) {
                throw new IllegalStateException(e);
            }
        }
        return mapa;
    }

    public static <T extends Record> T deMapa(Class<T> tipo, String id, Map<String, Object> dados) {
        RecordComponent[] componentes = tipo.getRecordComponents();
        Object[] valores = new Object[componentes.length];
        for (int i = 0; i < componentes.length; i++) {
            String nome = componentes[i].getName();
            valores[i] = nome.equals("id") ? id : converter(dados.get(nome), componentes[i].getType());
        }
        try {
            Class<?>[] tipos = Arrays.stream(componentes).map(RecordComponent::getType).toArray(Class<?>[]::new);
            return tipo.getDeclaredConstructor(tipos).newInstance(valores);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException("Falha ao ler documento " + id, e);
        }
    }

    private static Object converter(Object valor, Class<?> tipo) {
        if (tipo == int.class) {
            return valor == null ? 0 : ((Number) valor).intValue();
        }
        if (tipo == long.class) {
            return valor == null ? 0L : ((Number) valor).longValue();
        }
        if (tipo == Instant.class && valor instanceof Timestamp t) {
            return Instant.ofEpochSecond(t.getSeconds(), t.getNanos());
        }
        return valor;
    }
}
