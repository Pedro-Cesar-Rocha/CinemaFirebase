package com.ifgoiano.cinemafirebase.config;

import com.google.firebase.auth.FirebaseAuth;
import com.ifgoiano.cinemafirebase.security.AppCheckFilter;
import com.ifgoiano.cinemafirebase.security.FirebaseAuthFilter;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;

@Configuration
@EnableMethodSecurity
public class SecurityConfig {

    @Bean
    SecurityFilterChain filtros(HttpSecurity http, FirebaseAuth auth, FirebaseProperties props,
            @Value("${cinema.app-check.obrigatorio}") boolean appCheck) throws Exception {
        http.csrf(csrf -> csrf.disable())
                .sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(r -> r
                        .requestMatchers(HttpMethod.GET, "/api/filmes/**", "/api/salas/**", "/api/sessoes/**",
                                "/api/produtos/**", "/api/config").permitAll()
                        .requestMatchers(HttpMethod.POST, "/api/auth/registrar").permitAll()
                        .requestMatchers("/error").permitAll()
                        // View: front de testes (src/main/resources/static)
                        .requestMatchers(HttpMethod.GET, "/", "/index.html", "/css/**", "/js/**", "/favicon.ico")
                        .permitAll()
                        .anyRequest().authenticated())
                .exceptionHandling(e -> e.authenticationEntryPoint((request, response, ex) ->
                        response.sendError(HttpServletResponse.SC_UNAUTHORIZED, "Autenticacao necessaria")))
                .addFilterBefore(new FirebaseAuthFilter(auth), UsernamePasswordAuthenticationFilter.class);
        if (appCheck) {
            http.addFilterBefore(new AppCheckFilter(props), FirebaseAuthFilter.class);
        }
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
