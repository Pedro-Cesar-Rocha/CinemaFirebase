package com.ifgoiano.cinemafirebase.comum;

import com.google.cloud.Timestamp;

import java.lang.reflect.ParameterizedType;
import java.lang.reflect.RecordComponent;
import java.lang.reflect.Type;
import java.time.Instant;
import java.time.LocalDate;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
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
                c.getAccessor().setAccessible(true);
                mapa.put(c.getName(), paraFirestore(c.getAccessor().invoke(registro)));
            } catch (ReflectiveOperationException e) {
                throw new IllegalStateException(e);
            }
        }
        return mapa;
    }

    public static Object paraFirestore(Object valor) {
        return switch (valor) {
            case null -> null;
            case Instant i -> Timestamp.ofTimeSecondsAndNanos(i.getEpochSecond(), i.getNano());
            case LocalDate d -> d.toString();
            case Enum<?> e -> e.name();
            case Record r -> paraMapa(r);
            case List<?> lista -> lista.stream().map(Mapeador::paraFirestore).toList();
            default -> valor;
        };
    }

    public static <T> T deMapa(Class<T> tipo, String id, Map<String, Object> dados) {
        RecordComponent[] componentes = tipo.getRecordComponents();
        Object[] valores = new Object[componentes.length];
        for (int i = 0; i < componentes.length; i++) {
            String nome = componentes[i].getName();
            valores[i] = converter(nome.equals("id") ? id : dados.get(nome), componentes[i].getGenericType());
        }
        try {
            Class<?>[] tipos = Arrays.stream(componentes).map(RecordComponent::getType).toArray(Class<?>[]::new);
            var construtor = tipo.getDeclaredConstructor(tipos);
            construtor.setAccessible(true);
            return construtor.newInstance(valores);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException("Falha ao ler documento " + id, e);
        }
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    private static Object converter(Object valor, Type tipo) {
        if (tipo instanceof ParameterizedType p && p.getRawType() == List.class) {
            Type item = p.getActualTypeArguments()[0];
            return valor == null ? List.of() : ((List<?>) valor).stream().map(v -> converter(v, item)).toList();
        }
        Class<?> classe = (Class<?>) tipo;
        if (classe == long.class) {
            return valor == null ? 0L : ((Number) valor).longValue();
        }
        if (classe == int.class) {
            return valor == null ? 0 : ((Number) valor).intValue();
        }
        if (classe == double.class) {
            return valor == null ? 0d : ((Number) valor).doubleValue();
        }
        if (classe == boolean.class) {
            return valor != null && (Boolean) valor;
        }
        if (valor == null) {
            return null;
        }
        if (classe == Instant.class) {
            Timestamp t = (Timestamp) valor;
            return Instant.ofEpochSecond(t.getSeconds(), t.getNanos());
        }
        if (classe == LocalDate.class) {
            return LocalDate.parse((String) valor);
        }
        if (classe.isEnum()) {
            return Enum.valueOf((Class<Enum>) classe, (String) valor);
        }
        if (classe.isRecord()) {
            return deMapa(classe, null, (Map<String, Object>) valor);
        }
        return valor;
    }
}
