package com.bexai.stockmulti.controller.sucursal;

import com.bexai.stockmulti.config.AuthInterceptor;
import com.bexai.stockmulti.config.Permisos;
import com.bexai.stockmulti.model.sucursal.Sucursal;
import com.bexai.stockmulti.model.usuario.Rol;
import com.bexai.stockmulti.service.sucursal.SucursalService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestAttribute;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * CONTROLLER: expone los endpoints REST que consume la app con Retrofit.
 * Recibe la petición HTTP, llama al service y devuelve JSON.
 * Consultar: cualquier rol logueado. Crear/editar/activar/eliminar: GERENCIA o ADMINISTRADOR.
 */
@RestController
@RequestMapping("/api/sucursales")
@RequiredArgsConstructor
public class SucursalController {

    private final SucursalService service;

    // GET /api/sucursales            -> todas
    // GET /api/sucursales?activas=true -> solo las operativas (pantalla "Elegir sucursal")
    @GetMapping
    public List<Sucursal> listar(@RequestParam(defaultValue = "false") boolean activas) {
        return service.listar(activas);
    }

    // GET /api/sucursales/1
    @GetMapping("/{id}")
    public Sucursal buscar(@PathVariable Long id) {
        return service.buscar(id);
    }

    // POST /api/sucursales   body: {"nombre": "...", "direccion": "..."}
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)   // 201
    public Sucursal crear(@RequestAttribute(AuthInterceptor.ATTR_ROL) Rol rol,
                          @Valid @RequestBody Sucursal sucursal) {
        Permisos.exigir(rol, Rol.GERENCIA, Rol.ADMINISTRADOR);
        return service.crear(sucursal);
    }

    // PUT /api/sucursales/1  body: {"nombre": "...", "direccion": "...", "activa": true}
    @PutMapping("/{id}")
    public Sucursal actualizar(@RequestAttribute(AuthInterceptor.ATTR_ROL) Rol rol,
                               @PathVariable Long id, @Valid @RequestBody Sucursal sucursal) {
        Permisos.exigir(rol, Rol.GERENCIA, Rol.ADMINISTRADOR);
        return service.actualizar(id, sucursal);
    }

    // PATCH /api/sucursales/1/estado?activa=false  (Gestión de Tiendas de gerencia)
    @PatchMapping("/{id}/estado")
    public Sucursal cambiarEstado(@RequestAttribute(AuthInterceptor.ATTR_ROL) Rol rol,
                                  @PathVariable Long id, @RequestParam boolean activa) {
        Permisos.exigir(rol, Rol.GERENCIA, Rol.ADMINISTRADOR);
        return service.cambiarEstado(id, activa);
    }

    // DELETE /api/sucursales/1
    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)   // 204
    public void eliminar(@RequestAttribute(AuthInterceptor.ATTR_ROL) Rol rol, @PathVariable Long id) {
        Permisos.exigir(rol, Rol.GERENCIA, Rol.ADMINISTRADOR);
        service.eliminar(id);
    }
}
