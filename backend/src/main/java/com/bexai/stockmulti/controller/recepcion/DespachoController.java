package com.bexai.stockmulti.controller.recepcion;

import com.bexai.stockmulti.config.AuthInterceptor;
import com.bexai.stockmulti.config.Permisos;
import com.bexai.stockmulti.dto.recepcion.DespachoDto;
import com.bexai.stockmulti.dto.recepcion.DespachoRequest;
import com.bexai.stockmulti.model.usuario.Rol;
import com.bexai.stockmulti.service.recepcion.DespachoService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/** Despachos (cajas). Consultar: todos. Crear: GERENCIA o ADMINISTRADOR. */
@RestController
@RequestMapping("/api/despachos")
@RequiredArgsConstructor
public class DespachoController {

    private final DespachoService service;

    // GET /api/despachos/codigo/DSP-0042   (al leer el QR de la caja: hoja "Caja detectada")
    @GetMapping("/codigo/{codigo}")
    public DespachoDto porCodigo(@PathVariable String codigo) {
        return service.porCodigo(codigo);
    }

    // GET /api/despachos?sucursalId=1   (despachos aún no recibidos)
    @GetMapping
    public List<DespachoDto> pendientes(@RequestParam(required = false) Long sucursalId) {
        return service.pendientes(sucursalId);
    }

    // POST /api/despachos {"sucursalId":1,"proveedor":"...","guia":"...","lineas":[{"productoId":1,"esperado":10}]}
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public DespachoDto crear(@RequestAttribute(AuthInterceptor.ATTR_ROL) Rol rol,
                             @Valid @RequestBody DespachoRequest req) {
        Permisos.exigir(rol, Rol.GERENCIA, Rol.ADMINISTRADOR);
        return service.crear(req);
    }
}
