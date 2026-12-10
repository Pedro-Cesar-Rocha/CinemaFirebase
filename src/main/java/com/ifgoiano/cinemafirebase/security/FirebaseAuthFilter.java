package com.ifgoiano.cinemafirebase.security;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseAuthException;
import com.google.firebase.auth.FirebaseToken;
import com.ifgoiano.cinemafirebase.model.Papel;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpHeaders;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.List;

/** Valida o ID token do Firebase (e-mail/senha ou Google) enviado em Authorization: Bearer. */
@RequiredArgsConstructor
public class FirebaseAuthFilter extends OncePerRequestFilter {

    private final FirebaseAuth auth;

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        String header = request.getHeader(HttpHeaders.AUTHORIZATION);
        if (header != null && header.startsWith("Bearer ")) {
            try {
                FirebaseToken token = auth.verifyIdToken(header.substring(7), true);
                Usuario usuario = new Usuario(token.getUid(), token.getEmail(), token.getName(), papel(token));
                SecurityContextHolder.getContext().setAuthentication(new UsernamePasswordAuthenticationToken(
                        usuario, null, List.of(new SimpleGrantedAuthority("ROLE_" + usuario.papel()))));
            } catch (FirebaseAuthException | IllegalArgumentException e) {
                response.sendError(HttpServletResponse.SC_UNAUTHORIZED, "Token invalido ou expirado");
                return;
            }
        }
        chain.doFilter(request, response);
    }

    private static Papel papel(FirebaseToken token) {
        Object claim = token.getClaims().get("papel");
        for (Papel p : Papel.values()) {
            if (p.name().equals(claim)) {
                return p;
            }
        }
        return Papel.CLIENTE;
    }
}
