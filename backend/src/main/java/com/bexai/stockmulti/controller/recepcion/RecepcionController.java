package com.bexai.stockmulti.controller.recepcion;

import com.bexai.stockmulti.config.AuthInterceptor;
import com.bexai.stockmulti.config.Permisos;
import com.bexai.stockmulti.dto.recepcion.DanadoRequest;
import com.bexai.stockmulti.dto.recepcion.DecisionRequest;
import com.bexai.stockmulti.dto.recepcion.FijarRecibidoRequest;
import com.bexai.stockmulti.dto.recepcion.IncidenciaDto;
import com.bexai.stockmulti.dto.recepcion.IniciarRecepcionRequest;
import com.bexai.stockmulti.dto.recepcion.LecturaRecepcionDto;
import com.bexai.stockmulti.dto.recepcion.LineaRecepcionDto;
import com.bexai.stockmulti.dto.recepcion.RecepcionDto;
import com.bexai.stockmulti.dto.recepcion.RecibirRequest;
import com.bexai.stockmulti.model.recepcion.EstadoRecepcion;
import com.bexai.stockmulti.model.usuario.Rol;
import com.bexai.stockmulti.service.recepcion.RecepcionService;
import com.bexai.stockmulti.service.usuario.AccesoService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/** Recepción de cajas: el operador escanea y envía; el encargado decide y la marca revisada. */
@RestController
@RequestMapping("/api/recepciones")
@RequiredArgsConstructor
public class RecepcionController {

    private final RecepcionService service;
    private final AccesoService acceso;

    // POST /api/recepciones {"codigoDespacho":"DSP-0042","sucursalId":1}
    @PostMapping
    public RecepcionDto iniciar(@RequestAttribute(AuthInterceptor.ATTR_USUARIO_ID) Long usuarioId,
                                @RequestAttribute(AuthInterceptor.ATTR_ROL) Rol rol,
                                @Valid @RequestBody IniciarRecepcionRequest req) {
        Permisos.exigir(rol, Rol.OPERADOR);
        return service.iniciar(req.codigoDespacho(), req.sucursalId(), acceso.usuario(usuarioId));
    }

    // GET /api/recepciones?sucursalId=1&estado=ENVIADA   (cajas por revisar del encargado)
    @GetMapping
    public List<RecepcionDto> listar(@RequestParam(required = false) Long sucursalId,
                                     @RequestParam(defaultValue = "ENVIADA") EstadoRecepcion estado) {
        return service.listar(sucursalId, estado);
    }

    // GET /api/recepciones/incidencias   (para gerencia)
    @GetMapping("/incidencias")
    public List<IncidenciaDto> incidencias(@RequestAttribute(AuthInterceptor.ATTR_ROL) Rol rol) {
        Permisos.exigir(rol, Rol.GERENCIA, Rol.ADMINISTRADOR);
        return service.incidencias();
    }

    @GetMapping("/{id}")
    public RecepcionDto obtener(@PathVariable Long id) {
        return service.obtener(id);
    }

    // POST /api/recepciones/1/lecturas {"codigoBarras":"7800000000016"}   (+1 recibida)
    @PostMapping("/{id}/lecturas")
    public LecturaRecepcionDto recibir(@RequestAttribute(AuthInterceptor.ATTR_ROL) Rol rol,
                                       @PathVariable Long id, @Valid @RequestBody RecibirRequest req) {
        Permisos.exigir(rol, Rol.OPERADOR);
        return service.recibir(id, req.codigoBarras());
    }

    // PUT /api/recepciones/1/productos/3 {"recibido":10}
    @PutMapping("/{id}/productos/{productoId}")
    public RecepcionDto fijarRecibido(@RequestAttribute(AuthInterceptor.ATTR_ROL) Rol rol,
                                      @PathVariable Long id, @PathVariable Long productoId,
                                      @Valid @RequestBody FijarRecibidoRequest req) {
        Permisos.exigir(rol, Rol.OPERADOR);
        return service.fijarRecibido(id, productoId, req.recibido());
    }

    // PUT /api/recepciones/detalles/7/danado {"cantidad":2,"motivo":"Roto","nota":"..."}
    @PutMapping("/detalles/{detalleId}/danado")
    public LineaRecepcionDto danado(@RequestAttribute(AuthInterceptor.ATTR_ROL) Rol rol,
                                    @PathVariable Long detalleId, @Valid @RequestBody DanadoRequest req) {
        Permisos.exigir(rol, Rol.OPERADOR);
        return service.marcarDanado(detalleId, req);
    }

    // POST /api/recepciones/1/enviar   (las unidades buenas entran al stock)
    @PostMapping("/{id}/enviar")
    public RecepcionDto enviar(@RequestAttribute(AuthInterceptor.ATTR_USUARIO_ID) Long usuarioId,
                               @RequestAttribute(AuthInterceptor.ATTR_ROL) Rol rol, @PathVariable Long id) {
        Permisos.exigir(rol, Rol.OPERADOR);
        return service.enviar(id, acceso.usuario(usuarioId));
    }

    // PUT /api/recepciones/detalles/7/decision {"decision":"RECLAMAR"}
    @PutMapping("/detalles/{detalleId}/decision")
    public LineaRecepcionDto decidir(@RequestAttribute(AuthInterceptor.ATTR_USUARIO_ID) Long usuarioId,
                                     @RequestAttribute(AuthInterceptor.ATTR_ROL) Rol rol,
                                     @PathVariable Long detalleId, @Valid @RequestBody DecisionRequest req) {
        Permisos.exigir(rol, Rol.ENCARGADO);
        return service.decidir(detalleId, req.decision(), acceso.usuario(usuarioId));
    }

    // POST /api/recepciones/1/revisada
    @PostMapping("/{id}/revisada")
    public RecepcionDto revisada(@RequestAttribute(AuthInterceptor.ATTR_USUARIO_ID) Long usuarioId,
                                 @RequestAttribute(AuthInterceptor.ATTR_ROL) Rol rol, @PathVariable Long id) {
        Permisos.exigir(rol, Rol.ENCARGADO);
        acceso.verificarSucursal(usuarioId, rol, service.buscar(id).getSucursal().getId());
        return service.marcarRevisada(id);
    }
}
