package com.bexai.stockmulti.controller.inventario;

import com.bexai.stockmulti.config.AuthInterceptor;
import com.bexai.stockmulti.config.Permisos;
import com.bexai.stockmulti.dto.inventario.StockDto;
import com.bexai.stockmulti.model.usuario.Rol;
import com.bexai.stockmulti.service.inventario.StockService;
import com.bexai.stockmulti.service.usuario.AccesoService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/** Consultas de stock. El encargado solo puede ver su sucursal. */
@RestController
@RequestMapping("/api/stock")
@RequiredArgsConstructor
public class StockController {

    private final StockService service;
    private final AccesoService acceso;

    // GET /api/stock?sucursalId=1
    @GetMapping
    public List<StockDto> porSucursal(@RequestAttribute(AuthInterceptor.ATTR_USUARIO_ID) Long usuarioId,
                                      @RequestAttribute(AuthInterceptor.ATTR_ROL) Rol rol,
                                      @RequestParam Long sucursalId) {
        acceso.verificarSucursal(usuarioId, rol, sucursalId);
        return service.porSucursal(sucursalId);
    }

    // GET /api/stock/producto/3   (stock de un producto en cada sucursal)
    @GetMapping("/producto/{productoId}")
    public List<StockDto> porProducto(@PathVariable Long productoId) {
        return service.porProducto(productoId);
    }

    // GET /api/stock/global   (todas las sucursales: tablero y stock global de gerencia)
    @GetMapping("/global")
    public List<StockDto> global(@RequestAttribute(AuthInterceptor.ATTR_ROL) Rol rol) {
        Permisos.exigir(rol, Rol.GERENCIA, Rol.ADMINISTRADOR);
        return service.todo();
    }
}
