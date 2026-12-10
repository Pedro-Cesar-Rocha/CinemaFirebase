package com.ifgoiano.cinemafirebase.dto.response;

import java.time.Instant;
import java.util.List;

public record ReservaResponse(String sessaoId, List<String> assentos, Instant expiraEm) {
}
