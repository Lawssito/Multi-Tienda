package com.bexai.stockmulti.controller.inventario;

import com.bexai.stockmulti.config.AuthInterceptor;
import com.bexai.stockmulti.config.Permisos;
import com.bexai.stockmulti.dto.inventario.ProductoDto;
import com.bexai.stockmulti.dto.inventario.ProductoRequest;
import com.bexai.stockmulti.model.usuario.Rol;
import com.bexai.stockmulti.service.inventario.ProductoService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/** Catálogo de productos. Consultar: todos. Crear/editar/eliminar: GERENCIA o ADMINISTRADOR. */
@RestController
@RequestMapping("/api/productos")
@RequiredArgsConstructor
public class ProductoController {

    private final ProductoService service;

    // GET /api/productos?q=cafe   (busca por nombre, código o categoría)
    @GetMapping
    public List<ProductoDto> listar(@RequestParam(required = false) String q) {
        return service.listar(q);
    }

    @GetMapping("/{id}")
    public ProductoDto buscar(@PathVariable Long id) {
        return service.dto(service.buscar(id));
    }

    // GET /api/productos/codigo/7800000000016   (lo que lee el escáner)
    @GetMapping("/codigo/{codigo}")
    public ProductoDto porCodigo(@PathVariable String codigo) {
        return service.dto(service.buscarPorCodigo(codigo));
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ProductoDto crear(@RequestAttribute(AuthInterceptor.ATTR_ROL) Rol rol,
                             @Valid @RequestBody ProductoRequest req) {
        Permisos.exigir(rol, Rol.GERENCIA, Rol.ADMINISTRADOR);
        return service.crear(req);
    }

    @PutMapping("/{id}")
    public ProductoDto actualizar(@RequestAttribute(AuthInterceptor.ATTR_ROL) Rol rol,
                                  @PathVariable Long id, @Valid @RequestBody ProductoRequest req) {
        Permisos.exigir(rol, Rol.GERENCIA, Rol.ADMINISTRADOR);
        return service.actualizar(id, req);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void eliminar(@RequestAttribute(AuthInterceptor.ATTR_ROL) Rol rol, @PathVariable Long id) {
        Permisos.exigir(rol, Rol.GERENCIA, Rol.ADMINISTRADOR);
        service.eliminar(id);
    }
}
