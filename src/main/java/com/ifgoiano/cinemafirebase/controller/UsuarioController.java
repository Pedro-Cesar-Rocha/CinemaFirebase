package com.ifgoiano.cinemafirebase.controller;

import com.ifgoiano.cinemafirebase.model.Usuario;
import com.ifgoiano.cinemafirebase.service.UsuarioService;
import com.google.firebase.auth.FirebaseAuthException;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.security.Principal;
import java.util.List;

/** Somente para administradores, menos excluir a propria conta (ver SecurityConfig). */
@RestController
@RequestMapping("/api/usuarios")
@RequiredArgsConstructor
public class UsuarioController {

    private final UsuarioService service;

    @GetMapping
    List<Usuario> listar() throws FirebaseAuthException {
        return service.listar();
    }

    @PutMapping("/{uid}/admin")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void tornarAdmin(@PathVariable String uid, Principal quemPediu) throws FirebaseAuthException {
        service.definirAdmin(uid, true, quemPediu.getName());
    }

    @DeleteMapping("/{uid}/admin")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void removerAdmin(@PathVariable String uid, Principal quemPediu) throws FirebaseAuthException {
        service.definirAdmin(uid, false, quemPediu.getName());
    }

    // "eu" = a conta de quem esta logado
    @DeleteMapping("/eu")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void excluirPropria(Principal logado) throws FirebaseAuthException {
        service.excluirPropria(logado.getName());
    }

    @DeleteMapping("/{uid}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void excluirOutra(@PathVariable String uid, Principal quemPediu) throws FirebaseAuthException {
        service.excluirOutra(uid, quemPediu.getName());
    }
}
