package com.bexai.stockmulti.controller.reposicion;

import com.bexai.stockmulti.config.AuthInterceptor;
import com.bexai.stockmulti.config.Permisos;
import com.bexai.stockmulti.dto.reposicion.AlertaRevisadaDto;
import com.bexai.stockmulti.dto.reposicion.AlertaRevisadaRequest;
import com.bexai.stockmulti.model.usuario.Rol;
import com.bexai.stockmulti.service.reposicion.AlertaService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * Alertas revisadas por gerencia. Las alertas en sí (bajo mínimo, descalces, incidencias)
 * se calculan con /api/stock/global, /api/conteos/descalces y /api/recepciones/incidencias.
 */
@RestController
@RequestMapping("/api/alertas/revisadas")
@RequiredArgsConstructor
public class AlertaController {

    private final AlertaService service;

    @GetMapping
    public List<AlertaRevisadaDto> listar(@RequestAttribute(AuthInterceptor.ATTR_ROL) Rol rol) {
        Permisos.exigir(rol, Rol.GERENCIA, Rol.ADMINISTRADOR);
        return service.revisadas();
    }

    // POST /api/alertas/revisadas {"clave":"MIN:3:1","nota":"Despacho DSP-0044"}
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public AlertaRevisadaDto marcar(@RequestAttribute(AuthInterceptor.ATTR_ROL) Rol rol,
                                    @Valid @RequestBody AlertaRevisadaRequest req) {
        Permisos.exigir(rol, Rol.GERENCIA, Rol.ADMINISTRADOR);
        return service.marcar(req);
    }

    @DeleteMapping("/{clave}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void desmarcar(@RequestAttribute(AuthInterceptor.ATTR_ROL) Rol rol, @PathVariable String clave) {
        Permisos.exigir(rol, Rol.GERENCIA, Rol.ADMINISTRADOR);
        service.desmarcar(clave);
    }
}
