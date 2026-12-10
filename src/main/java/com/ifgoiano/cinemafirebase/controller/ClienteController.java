package com.ifgoiano.cinemafirebase.controller;

import com.ifgoiano.cinemafirebase.dto.request.PapelRequest;
import com.ifgoiano.cinemafirebase.dto.request.PerfilRequest;
import com.ifgoiano.cinemafirebase.dto.request.RegistroRequest;
import com.ifgoiano.cinemafirebase.model.Cliente;
import com.ifgoiano.cinemafirebase.security.Usuario;
import com.ifgoiano.cinemafirebase.service.ClienteService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

@RestController
@RequiredArgsConstructor
public class ClienteController {

    private final ClienteService service;

    @PostMapping("/api/auth/registrar")
    @ResponseStatus(HttpStatus.CREATED)
    Cliente registrar(@Valid @RequestBody RegistroRequest registro) throws Exception {
        return service.registrar(registro);
    }

    /** Primeiro acesso (inclusive via Google) cria o cadastro a partir do token. */
    @GetMapping("/api/clientes/eu")
    Cliente eu(@AuthenticationPrincipal Usuario usuario) {
        return service.obterOuCriar(usuario);
    }

    @PutMapping("/api/clientes/eu")
    Cliente atualizarMeuPerfil(@Valid @RequestBody PerfilRequest perfil, @AuthenticationPrincipal Usuario usuario)
            throws Exception {
        service.obterOuCriar(usuario);
        return service.atualizar(usuario.uid(), perfil, usuario);
    }

    @DeleteMapping("/api/clientes/eu")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void excluirMinhaConta(@AuthenticationPrincipal Usuario usuario) throws Exception {
        service.excluir(usuario.uid());
    }

    @GetMapping("/api/clientes")
    @PreAuthorize("hasAnyRole('ADMIN','ATENDENTE')")
    List<Cliente> listar(@RequestParam(required = false) String apos,
            @RequestParam(defaultValue = "20") int limite) {
        return service.listar(apos, limite);
    }

    @GetMapping("/api/clientes/{uid}")
    @PreAuthorize("hasAnyRole('ADMIN','ATENDENTE')")
    Cliente buscar(@PathVariable String uid) {
        return service.buscar(uid);
    }

    @PutMapping("/api/clientes/{uid}")
    @PreAuthorize("hasRole('ADMIN')")
    Cliente atualizar(@PathVariable String uid, @Valid @RequestBody PerfilRequest perfil,
            @AuthenticationPrincipal Usuario usuario) throws Exception {
        return service.atualizar(uid, perfil, usuario);
    }

    @PutMapping("/api/clientes/{uid}/papel")
    @PreAuthorize("hasRole('ADMIN')")
    Cliente definirPapel(@PathVariable String uid, @Valid @RequestBody PapelRequest novo) throws Exception {
        return service.definirPapel(uid, novo.papel());
    }

    @PostMapping("/api/clientes/{uid}/link-redefinicao-senha")
    @PreAuthorize("hasRole('ADMIN')")
    Map<String, String> linkRedefinicao(@PathVariable String uid) throws Exception {
        return Map.of("link", service.linkRedefinicaoSenha(uid));
    }

    @DeleteMapping("/api/clientes/{uid}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PreAuthorize("hasRole('ADMIN')")
    void excluir(@PathVariable String uid) throws Exception {
        service.excluir(uid);
    }
}
