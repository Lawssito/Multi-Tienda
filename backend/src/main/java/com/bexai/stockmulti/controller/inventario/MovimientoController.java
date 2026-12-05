package com.bexai.stockmulti.controller.inventario;

import com.bexai.stockmulti.config.AuthInterceptor;
import com.bexai.stockmulti.config.Permisos;
import com.bexai.stockmulti.dto.inventario.CantidadRequest;
import com.bexai.stockmulti.dto.inventario.MovimientoDto;
import com.bexai.stockmulti.dto.inventario.MovimientoRequest;
import com.bexai.stockmulti.dto.inventario.ResumenDiaDto;
import com.bexai.stockmulti.model.inventario.TipoMovimiento;
import com.bexai.stockmulti.model.usuario.Rol;
import com.bexai.stockmulti.service.inventario.MovimientoService;
import com.bexai.stockmulti.service.usuario.AccesoService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * Movimientos de stock. Registrar/corregir/deshacer: OPERADOR o ENCARGADO (este último solo
 * en su sucursal). Consultar historial: todos (el encargado, solo su sucursal).
 */
@RestController
@RequestMapping("/api/movimientos")
@RequiredArgsConstructor
public class MovimientoController {

    private final MovimientoService service;
    private final AccesoService acceso;

    // GET /api/movimientos?sucursalId=1&tipo=SALIDA&desde=1733270400000&hasta=...&limite=100
    @GetMapping
    public List<MovimientoDto> historial(@RequestAttribute(AuthInterceptor.ATTR_USUARIO_ID) Long usuarioId,
                                         @RequestAttribute(AuthInterceptor.ATTR_ROL) Rol rol,
                                         @RequestParam(required = false) Long sucursalId,
                                         @RequestParam(required = false) Long productoId,
                                         @RequestParam(required = false) TipoMovimiento tipo,
                                         @RequestParam(required = false) Long desde,
                                         @RequestParam(required = false) Long hasta,
                                         @RequestParam(defaultValue = "100") int limite) {
        if (rol == Rol.ENCARGADO) {
            if (sucursalId == null) {
                sucursalId = acceso.usuario(usuarioId).getSucursal().getId();
            }
            acceso.verificarSucursal(usuarioId, rol, sucursalId);
        }
        return service.historial(sucursalId, productoId, tipo, desde, hasta, limite);
    }

    // GET /api/movimientos/resumen?sucursalId=1   (tarjeta "Hoy")
    @GetMapping("/resumen")
    public ResumenDiaDto resumen(@RequestParam Long sucursalId) {
        return service.resumenDelDia(sucursalId);
    }

    // POST /api/movimientos  {"productoId":1,"sucursalId":1,"tipo":"SALIDA","cantidad":2}
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public MovimientoDto registrar(@RequestAttribute(AuthInterceptor.ATTR_USUARIO_ID) Long usuarioId,
                                   @RequestAttribute(AuthInterceptor.ATTR_ROL) Rol rol,
                                   @Valid @RequestBody MovimientoRequest req) {
        Permisos.exigir(rol, Rol.OPERADOR, Rol.ENCARGADO);
        acceso.verificarSucursal(usuarioId, rol, req.sucursalId());
        return service.registrar(req, usuarioId);
    }

    // PUT /api/movimientos/5  {"cantidad": 3}   (corrige y aplica solo la diferencia al stock)
    @PutMapping("/{id}")
    public MovimientoDto corregir(@RequestAttribute(AuthInterceptor.ATTR_USUARIO_ID) Long usuarioId,
                                  @RequestAttribute(AuthInterceptor.ATTR_ROL) Rol rol,
                                  @PathVariable Long id, @Valid @RequestBody CantidadRequest req) {
        Permisos.exigir(rol, Rol.OPERADOR, Rol.ENCARGADO);
        acceso.verificarSucursal(usuarioId, rol, service.buscar(id).getSucursal().getId());
        return service.corregir(id, req);
    }

    // DELETE /api/movimientos/5   (descartar: revierte el stock)
    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void eliminar(@RequestAttribute(AuthInterceptor.ATTR_USUARIO_ID) Long usuarioId,
                         @RequestAttribute(AuthInterceptor.ATTR_ROL) Rol rol,
                         @PathVariable Long id) {
        Permisos.exigir(rol, Rol.OPERADOR, Rol.ENCARGADO);
        acceso.verificarSucursal(usuarioId, rol, service.buscar(id).getSucursal().getId());
        service.eliminar(id);
    }
}
