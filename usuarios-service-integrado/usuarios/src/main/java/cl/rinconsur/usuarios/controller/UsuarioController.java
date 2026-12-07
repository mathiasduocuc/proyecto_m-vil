package cl.rinconsur.usuarios.controller;

import cl.rinconsur.usuarios.model.UsuarioResponse;
import cl.rinconsur.usuarios.service.UsuarioService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;
import java.util.List;

@RestController
@RequestMapping("/api/usuarios")
@RequiredArgsConstructor
public class UsuarioController {

    private final UsuarioService usuarioService;

    @GetMapping
    public List<UsuarioResponse> listarUsuarios(
            @AuthenticationPrincipal Jwt jwt) {
        return usuarioService.listarUsuarios(jwt.getTokenValue());
    }
}