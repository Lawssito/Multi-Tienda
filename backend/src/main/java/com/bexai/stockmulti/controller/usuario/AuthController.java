package com.bexai.stockmulti.controller.usuario;

import com.bexai.stockmulti.config.WebConfig;
import com.bexai.stockmulti.dto.comun.MensajeResponse;
import com.bexai.stockmulti.dto.usuario.LoginRequest;
import com.bexai.stockmulti.dto.usuario.LoginResponse;
import com.bexai.stockmulti.dto.usuario.RegistroRequest;
import com.bexai.stockmulti.dto.usuario.RestablecerPasswordRequest;
import com.bexai.stockmulti.dto.usuario.SolicitarCodigoRequest;
import com.bexai.stockmulti.dto.usuario.UsuarioDto;
import com.bexai.stockmulti.service.usuario.AuthService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/**
 * CONTROLLER de autenticación. Rutas PÚBLICAS (no piden token, ver WebConfig).
 */
@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
public class AuthController {

    private final AuthService authService;

    // POST /api/auth/login  {"email": "...", "password": "..."}  -> token + usuario
    @PostMapping("/login")
    public LoginResponse login(@Valid @RequestBody LoginRequest req) {
        return authService.login(req);
    }

    // POST /api/auth/registro  {"nombre","email","telefono","password"} -> cuenta pendiente
    @PostMapping("/registro")
    @ResponseStatus(HttpStatus.CREATED)
    public UsuarioDto registro(@Valid @RequestBody RegistroRequest req) {
        return authService.registrar(req);
    }

    // POST /api/auth/recuperar  {"email": "..."} -> genera el código de 6 dígitos
    @PostMapping("/recuperar")
    public MensajeResponse recuperar(@Valid @RequestBody SolicitarCodigoRequest req) {
        return authService.solicitarCodigo(req.email());
    }

    // POST /api/auth/restablecer  {"email","codigo","nuevaPassword"}
    @PostMapping("/restablecer")
    public MensajeResponse restablecer(@Valid @RequestBody RestablecerPasswordRequest req) {
        return authService.restablecer(req);
    }
}
