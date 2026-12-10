package com.ifgoiano.cinemafirebase.seguranca;

import com.ifgoiano.cinemafirebase.config.FirebaseProperties;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtException;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;

/** Firebase App Check: aceita apenas chamadas vindas de apps registrados no projeto. */
class AppCheckFilter extends OncePerRequestFilter {

    private final JwtDecoder decoder =
            NimbusJwtDecoder.withJwkSetUri("https://firebaseappcheck.googleapis.com/v1/jwks").build();
    private final String projectNumber;

    AppCheckFilter(FirebaseProperties props) {
        this.projectNumber = props.projectNumber();
    }

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        return !request.getRequestURI().startsWith("/api/");
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        if (!valido(request.getHeader("X-Firebase-AppCheck"))) {
            response.sendError(HttpServletResponse.SC_UNAUTHORIZED, "Token do App Check ausente ou invalido");
            return;
        }
        chain.doFilter(request, response);
    }

    private boolean valido(String token) {
        if (token == null) {
            return false;
        }
        try {
            Jwt jwt = decoder.decode(token);
            return ("https://firebaseappcheck.googleapis.com/" + projectNumber).equals(jwt.getClaimAsString("iss"))
                    && jwt.getAudience().contains("projects/" + projectNumber);
        } catch (JwtException e) {
            return false;
        }
    }
}
