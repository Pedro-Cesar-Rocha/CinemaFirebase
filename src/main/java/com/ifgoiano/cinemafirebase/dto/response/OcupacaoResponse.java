package com.ifgoiano.cinemafirebase.dto.response;

public record OcupacaoResponse(String sessaoId, long vendidos, long reservados, long livres, String fonte) {
}
