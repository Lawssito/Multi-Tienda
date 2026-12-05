package com.bexai.stockmulti.controller.reposicion;

import com.bexai.stockmulti.config.AuthInterceptor;
import com.bexai.stockmulti.config.Permisos;
import com.bexai.stockmulti.dto.comun.MotivoRequest;
import com.bexai.stockmulti.dto.reposicion.AprobarReposicionRequest;
import com.bexai.stockmulti.dto.reposicion.ReposicionDto;
import com.bexai.stockmulti.dto.reposicion.ReposicionRequest;
import com.bexai.stockmulti.model.reposicion.EstadoReposicion;
import com.bexai.stockmulti.model.usuario.Rol;
import com.bexai.stockmulti.service.reposicion.ReposicionService;
import com.bexai.stockmulti.service.usuario.AccesoService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/** Reposiciones: el ENCARGADO las declara; GERENCIA las aprueba (crea despacho) o rechaza. */
@RestController
@RequestMapping("/api/reposiciones")
@RequiredArgsConstructor
public class ReposicionController {

    private final ReposicionService service;
    private final AccesoService acceso;

    // GET /api/reposiciones?sucursalId=1&estado=PENDIENTE
    @GetMapping
    public List<ReposicionDto> listar(@RequestParam(required = false) Long sucursalId,
                                      @RequestParam(required = false) EstadoReposicion estado) {
        return service.listar(sucursalId, estado);
    }

    // POST /api/reposiciones {"sucursalId":1,"productoId":4,"cantidad":20,"urgente":true,"nota":"..."}
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ReposicionDto crear(@RequestAttribute(AuthInterceptor.ATTR_USUARIO_ID) Long usuarioId,
                               @RequestAttribute(AuthInterceptor.ATTR_ROL) Rol rol,
                               @Valid @RequestBody ReposicionRequest req) {
        Permisos.exigir(rol, Rol.ENCARGADO);
        acceso.verificarSucursal(usuarioId, rol, req.sucursalId());
        return service.crear(req, acceso.usuario(usuarioId));
    }

    // POST /api/reposiciones/1/aprobar {"cantidad":20,"proveedor":"Distribuidora Andes"}
    @PostMapping("/{id}/aprobar")
    public ReposicionDto aprobar(@RequestAttribute(AuthInterceptor.ATTR_ROL) Rol rol,
                                 @PathVariable Long id, @Valid @RequestBody AprobarReposicionRequest req) {
        Permisos.exigir(rol, Rol.GERENCIA);
        return service.aprobar(id, req);
    }

    // POST /api/reposiciones/1/rechazar {"motivo":"Sin presupuesto este mes"}
    @PostMapping("/{id}/rechazar")
    public ReposicionDto rechazar(@RequestAttribute(AuthInterceptor.ATTR_ROL) Rol rol,
                                  @PathVariable Long id, @Valid @RequestBody MotivoRequest req) {
        Permisos.exigir(rol, Rol.GERENCIA);
        return service.rechazar(id, req.motivo());
    }

    // DELETE /api/reposiciones/1 (solo las ya aprobadas o rechazadas)
    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void eliminar(@RequestAttribute(AuthInterceptor.ATTR_USUARIO_ID) Long usuarioId,
                         @RequestAttribute(AuthInterceptor.ATTR_ROL) Rol rol, @PathVariable Long id) {
        Permisos.exigir(rol, Rol.ENCARGADO);
        acceso.verificarSucursal(usuarioId, rol, service.buscar(id).getSucursal().getId());
        service.eliminar(id);
    }
}
