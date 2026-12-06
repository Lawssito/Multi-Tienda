package com.bexai.stockmulti.controller.usuario;

import com.bexai.stockmulti.config.AuthInterceptor;
import com.bexai.stockmulti.config.Permisos;
import com.bexai.stockmulti.dto.comun.MensajeResponse;
import com.bexai.stockmulti.dto.usuario.AsignarRolRequest;
import com.bexai.stockmulti.dto.usuario.CambiarPasswordRequest;
import com.bexai.stockmulti.dto.usuario.PerfilRequest;
import com.bexai.stockmulti.dto.usuario.RecuperacionDto;
import com.bexai.stockmulti.dto.usuario.UsuarioDto;
import com.bexai.stockmulti.model.usuario.Rol;
import com.bexai.stockmulti.service.usuario.UsuarioService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestAttribute;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * CONTROLLER de usuarios. Todas las rutas exigen token.
 * @RequestAttribute recibe el id y el rol que dejó el AuthInterceptor al validar el token.
 */
@RestController
@RequestMapping("/api/usuarios")
@RequiredArgsConstructor
public class UsuarioController {

    private final UsuarioService usuarioService;

    // ---------- Perfil propio: cualquier rol ----------

    // GET /api/usuarios/me
    @GetMapping("/me")
    public UsuarioDto miPerfil(@RequestAttribute(AuthInterceptor.ATTR_USUARIO_ID) Long usuarioId) {
        return usuarioService.miPerfil(usuarioId);
    }

    // PUT /api/usuarios/me  {"nombre": "...", "telefono": "..."}
    @PutMapping("/me")
    public UsuarioDto actualizarPerfil(@RequestAttribute(AuthInterceptor.ATTR_USUARIO_ID) Long usuarioId,
                                       @Valid @RequestBody PerfilRequest req) {
        return usuarioService.actualizarPerfil(usuarioId, req);
    }

    // PUT /api/usuarios/me/password  {"actual": "...", "nueva": "..."}
    @PutMapping("/me/password")
    public MensajeResponse cambiarPassword(@RequestAttribute(AuthInterceptor.ATTR_USUARIO_ID) Long usuarioId,
                                           @Valid @RequestBody CambiarPasswordRequest req) {
        usuarioService.cambiarPassword(usuarioId, req);
        return MensajeResponse.of("Contraseña actualizada");
    }

    // ---------- Administración: solo ADMINISTRADOR ----------

    // GET /api/usuarios            -> todos
    // GET /api/usuarios?pendientes=true -> cuentas por aprobar
    @GetMapping
    public List<UsuarioDto> listar(@RequestAttribute(AuthInterceptor.ATTR_ROL) Rol rol,
                                   @RequestParam(defaultValue = "false") boolean pendientes) {
        Permisos.exigir(rol, Rol.ADMINISTRADOR);
        return usuarioService.listar(pendientes);
    }

    // GET /api/usuarios/recuperaciones -> códigos de recuperación vigentes para entregar al usuario
    @GetMapping("/recuperaciones")
    public List<RecuperacionDto> recuperaciones(@RequestAttribute(AuthInterceptor.ATTR_ROL) Rol rol) {
        Permisos.exigir(rol, Rol.ADMINISTRADOR);
        return usuarioService.recuperaciones();
    }

    // PUT /api/usuarios/5/acceso  {"rol": "ENCARGADO", "sucursalId": 1, "activo": true}
    @PutMapping("/{id}/acceso")
    public UsuarioDto asignarAcceso(@RequestAttribute(AuthInterceptor.ATTR_ROL) Rol rol,
                                    @PathVariable Long id,
                                    @Valid @RequestBody AsignarRolRequest req) {
        Permisos.exigir(rol, Rol.ADMINISTRADOR);
        return usuarioService.asignarAcceso(id, req);
    }

    // DELETE /api/usuarios/5
    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void eliminar(@RequestAttribute(AuthInterceptor.ATTR_ROL) Rol rol,
                         @RequestAttribute(AuthInterceptor.ATTR_USUARIO_ID) Long usuarioId,
                         @PathVariable Long id) {
        Permisos.exigir(rol, Rol.ADMINISTRADOR);
        usuarioService.eliminar(id, usuarioId);
    }
}
