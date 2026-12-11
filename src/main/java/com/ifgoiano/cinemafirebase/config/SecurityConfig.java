package com.ifgoiano.cinemafirebase.config;

import com.ifgoiano.cinemafirebase.security.FirebaseAuthFilter;
import com.google.firebase.auth.FirebaseAuth;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;

/** A pagina e publica. Logado, ve o catalogo e compra ingressos; o resto da API e so do administrador. */
@Configuration
public class SecurityConfig {

    @Bean
    SecurityFilterChain filtros(HttpSecurity http, FirebaseAuth auth) throws Exception {
        http.csrf(csrf -> csrf.disable())
                .sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(r -> r
                        .requestMatchers("/error").permitAll()
                        .requestMatchers(HttpMethod.GET, "/", "/index.html", "/app.js", "/style.css", "/favicon.ico")
                        .permitAll()
                        .requestMatchers(HttpMethod.GET, "/api/filmes/**", "/api/salas/**", "/api/sessoes/**")
                        .authenticated()
                        .requestMatchers(HttpMethod.GET, "/api/ingressos/meus").authenticated()
                        .requestMatchers(HttpMethod.POST, "/api/ingressos/comprar").authenticated()
                        .requestMatchers(HttpMethod.DELETE, "/api/usuarios/eu").authenticated()
                        .requestMatchers("/api/**").hasRole("ADMIN")
                        .anyRequest().authenticated())
                .exceptionHandling(e -> e.authenticationEntryPoint((request, response, ex) ->
                        response.sendError(HttpServletResponse.SC_UNAUTHORIZED, "Autenticacao necessaria")))
                .addFilterBefore(new FirebaseAuthFilter(auth), UsernamePasswordAuthenticationFilter.class);
        return http.build();
    }

    /** Evita o usuario/senha padrao do Spring: a autenticacao e toda do Firebase. */
    @Bean
    AuthenticationManager semLoginLocal() {
        return authentication -> {
            throw new BadCredentialsException("Use o Firebase Authentication");
        };
    }
}
