package com.ifgoiano.cinemafirebase.dto.response;

import java.util.List;

public record MapaAssentosResponse(String sessaoId, List<String> livres, List<String> reservados,
        List<String> vendidos, List<String> pcd) {
}
