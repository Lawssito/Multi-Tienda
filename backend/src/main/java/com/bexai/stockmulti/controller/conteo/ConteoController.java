package com.bexai.stockmulti.controller.conteo;

import com.bexai.stockmulti.config.AuthInterceptor;
import com.bexai.stockmulti.config.Permisos;
import com.bexai.stockmulti.dto.comun.IdSucursalRequest;
import com.bexai.stockmulti.dto.conteo.ContarRequest;
import com.bexai.stockmulti.dto.conteo.ConteoDto;
import com.bexai.stockmulti.dto.conteo.DescalceDto;
import com.bexai.stockmulti.dto.conteo.LineaConteoDto;
import com.bexai.stockmulti.model.conteo.EstadoConteo;
import com.bexai.stockmulti.model.usuario.Rol;
import com.bexai.stockmulti.service.conteo.ConteoService;
import com.bexai.stockmulti.service.usuario.AccesoService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/** Conteos masivos: el operador cuenta y envía; el encargado aprueba o rechaza. */
@RestController
@RequestMapping("/api/conteos")
@RequiredArgsConstructor
public class ConteoController {

    private final ConteoService service;
    private final AccesoService acceso;

    // POST /api/conteos  {"sucursalId":1}   (retoma el que está en curso o crea uno)
    @PostMapping
    public ConteoDto iniciar(@RequestAttribute(AuthInterceptor.ATTR_USUARIO_ID) Long usuarioId,
                             @RequestAttribute(AuthInterceptor.ATTR_ROL) Rol rol,
                             @Valid @RequestBody IdSucursalRequest req) {
        Permisos.exigir(rol, Rol.OPERADOR);
        return service.iniciar(req.sucursalId(), acceso.usuario(usuarioId));
    }

    // GET /api/conteos?sucursalId=1&estado=ENVIADO   (conteos que esperan revisión)
    @GetMapping
    public List<ConteoDto> listar(@RequestParam(required = false) Long sucursalId,
                                  @RequestParam(defaultValue = "ENVIADO") EstadoConteo estado) {
        return service.listar(sucursalId, estado);
    }

    // GET /api/conteos/ultimo?sucursalId=1
    @GetMapping("/ultimo")
    public ConteoDto ultimo(@RequestParam Long sucursalId) {
        return service.ultimo(sucursalId);
    }

    // GET /api/conteos/descalces   (diferencias para las alertas de gerencia)
    @GetMapping("/descalces")
    public List<DescalceDto> descalces(@RequestAttribute(AuthInterceptor.ATTR_ROL) Rol rol) {
        Permisos.exigir(rol, Rol.GERENCIA, Rol.ADMINISTRADOR);
        return service.descalces();
    }

    @GetMapping("/{id}")
    public ConteoDto obtener(@PathVariable Long id) {
        return service.obtener(id);
    }

    // PUT /api/conteos/1/productos/3  {"contado":12,"recontar":false}
    @PutMapping("/{id}/productos/{productoId}")
    public LineaConteoDto contar(@RequestAttribute(AuthInterceptor.ATTR_ROL) Rol rol,
                                 @PathVariable Long id, @PathVariable Long productoId,
                                 @Valid @RequestBody ContarRequest req) {
        Permisos.exigir(rol, Rol.OPERADOR);
        return service.contar(id, productoId, req);
    }

    @PostMapping("/{id}/enviar")
    public ConteoDto enviar(@RequestAttribute(AuthInterceptor.ATTR_ROL) Rol rol, @PathVariable Long id) {
        Permisos.exigir(rol, Rol.OPERADOR);
        return service.enviar(id);
    }

    @PostMapping("/{id}/aprobar")
    public ConteoDto aprobar(@RequestAttribute(AuthInterceptor.ATTR_USUARIO_ID) Long usuarioId,
                             @RequestAttribute(AuthInterceptor.ATTR_ROL) Rol rol, @PathVariable Long id) {
        revisor(usuarioId, rol, id);
        return service.aprobar(id, acceso.usuario(usuarioId));
    }

    @PostMapping("/{id}/rechazar")
    public ConteoDto rechazar(@RequestAttribute(AuthInterceptor.ATTR_USUARIO_ID) Long usuarioId,
                              @RequestAttribute(AuthInterceptor.ATTR_ROL) Rol rol, @PathVariable Long id) {
        revisor(usuarioId, rol, id);
        return service.rechazar(id);
    }

    // Aprueba/rechaza el encargado de ESA sucursal (o gerencia)
    private void revisor(Long usuarioId, Rol rol, Long conteoId) {
        Permisos.exigir(rol, Rol.ENCARGADO, Rol.GERENCIA);
        acceso.verificarSucursal(usuarioId, rol, service.buscar(conteoId).getSucursal().getId());
    }
}
