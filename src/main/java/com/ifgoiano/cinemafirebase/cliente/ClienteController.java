package com.ifgoiano.cinemafirebase.cliente;

import com.ifgoiano.cinemafirebase.seguranca.Papel;
import com.ifgoiano.cinemafirebase.seguranca.Usuario;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Past;
import jakarta.validation.constraints.Size;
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

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

@RestController
public class ClienteController {

    public record Registro(
            @NotBlank String nome,
            @NotBlank @Email String email,
            @NotBlank @Size(min = 8, message = "a senha precisa de ao menos 8 caracteres") String senha,
            @NotBlank String cpf,
            @NotNull @Past LocalDate dataNascimento,
            String telefone) {
    }

    public record Perfil(@NotBlank String nome, String cpf, @Past LocalDate dataNascimento, String telefone) {
    }

    public record NovoPapel(@NotNull Papel papel) {
    }

    private final ClienteService service;

    public ClienteController(ClienteService service) {
        this.service = service;
    }

    @PostMapping("/api/auth/registrar")
    @ResponseStatus(HttpStatus.CREATED)
    Cliente registrar(@Valid @RequestBody Registro registro) throws Exception {
        return service.registrar(registro);
    }

    /** Primeiro acesso (inclusive via Google) cria o cadastro a partir do token. */
    @GetMapping("/api/clientes/eu")
    Cliente eu(@AuthenticationPrincipal Usuario usuario) {
        return service.obterOuCriar(usuario);
    }

    @PutMapping("/api/clientes/eu")
    Cliente atualizarMeuPerfil(@Valid @RequestBody Perfil perfil, @AuthenticationPrincipal Usuario usuario)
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
    Cliente atualizar(@PathVariable String uid, @Valid @RequestBody Perfil perfil,
            @AuthenticationPrincipal Usuario usuario) throws Exception {
        return service.atualizar(uid, perfil, usuario);
    }

    @PutMapping("/api/clientes/{uid}/papel")
    @PreAuthorize("hasRole('ADMIN')")
    Cliente definirPapel(@PathVariable String uid, @Valid @RequestBody NovoPapel novo) throws Exception {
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
