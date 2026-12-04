package com.bexai.stockmulti.service.inventario;

import com.bexai.stockmulti.dto.inventario.CantidadRequest;
import com.bexai.stockmulti.dto.inventario.MovimientoDto;
import com.bexai.stockmulti.dto.inventario.MovimientoRequest;
import com.bexai.stockmulti.dto.inventario.ResumenDiaDto;
import com.bexai.stockmulti.model.inventario.Movimiento;
import com.bexai.stockmulti.model.inventario.TipoMovimiento;
import com.bexai.stockmulti.repository.inventario.MovimientoRepository;
import com.bexai.stockmulti.service.sucursal.SucursalService;
import com.bexai.stockmulti.service.usuario.AccesoService;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;

/** SERVICE de movimientos: registrar, corregir, deshacer, historial y resumen del día. */
@Service
@RequiredArgsConstructor
public class MovimientoService {

    public static final String MOTIVO_CONTEO = "Conteo masivo";

    private final MovimientoRepository movimientoRepository;
    private final ExistenciasService existencias;
    private final ProductoService productoService;
    private final SucursalService sucursalService;
    private final AccesoService accesoService;

    // Zona horaria para saber cuándo empieza "hoy" (en Render el servidor está en UTC)
    @Value("${app.zona-horaria:America/Santiago}")
    private String zonaHoraria;

    public Movimiento buscar(Long id) {
        return movimientoRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Movimiento " + id + " no encontrado"));
    }

    public List<MovimientoDto> historial(Long sucursalId, Long productoId, TipoMovimiento tipo,
                                         Long desde, Long hasta, int limite) {
        return movimientoRepository.buscar(sucursalId, productoId, tipo,
                        desde == null ? Instant.EPOCH : Instant.ofEpochMilli(desde),
                        hasta == null ? Instant.parse("2999-12-31T00:00:00Z") : Instant.ofEpochMilli(hasta),
                        PageRequest.of(0, Math.min(Math.max(limite, 1), 500)))
                .stream().map(MovimientoDto::from).toList();
    }

    @Transactional
    public MovimientoDto registrar(MovimientoRequest req, Long usuarioId) {
        validar(req.tipo(), req.cantidad(), req.motivo());
        var producto = productoService.buscar(req.productoId());
        var sucursal = sucursalService.buscar(req.sucursalId());
        if (!sucursal.isActiva()) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "La sucursal " + sucursal.getNombre() + " está deshabilitada");
        }
        var m = existencias.registrar(producto, sucursal, accesoService.usuario(usuarioId),
                req.tipo(), req.cantidad(), limpiar(req.motivo()));
        return MovimientoDto.from(m);
    }

    /**
     * Corrige la cantidad de un movimiento (el operador escanea varias veces el mismo producto
     * o lo cambia en la hoja "Cambiar cantidad"). Aplica al stock solo la diferencia.
     */
    @Transactional
    public MovimientoDto corregir(Long id, CantidadRequest req) {
        Movimiento m = buscar(id);
        String motivo = m.getTipo() == TipoMovimiento.AJUSTE && req.motivo() != null ? limpiar(req.motivo()) : m.getMotivo();
        validar(m.getTipo(), req.cantidad(), motivo);

        int deltaNuevo = switch (m.getTipo()) {
            case ENTRADA -> req.cantidad();
            case SALIDA -> -req.cantidad();
            case AJUSTE -> req.cantidad() - m.getStockAnterior();
        };
        existencias.aplicarDelta(m.getProducto(), m.getSucursal(), deltaNuevo - m.delta());

        m.setCantidad(req.cantidad());
        m.setMotivo(motivo);
        m.setStockPosterior(m.getStockAnterior() + deltaNuevo);
        return MovimientoDto.from(movimientoRepository.save(m));
    }

    /** Deshace un movimiento ("Descartar"): revierte su efecto en el stock y lo borra. */
    @Transactional
    public void eliminar(Long id) {
        Movimiento m = buscar(id);
        existencias.aplicarDelta(m.getProducto(), m.getSucursal(), -m.delta());
        movimientoRepository.delete(m);
    }

    /** Entradas, salidas, movimientos y productos contados HOY en la sucursal. */
    public ResumenDiaDto resumenDelDia(Long sucursalId) {
        ZoneId zona = ZoneId.of(zonaHoraria);
        Instant inicioDelDia = LocalDate.now(zona).atStartOfDay(zona).toInstant();
        List<Movimiento> hoy = movimientoRepository.findBySucursalIdAndFechaHoraGreaterThanEqual(sucursalId, inicioDelDia);
        int entradas = hoy.stream().filter(m -> m.getTipo() == TipoMovimiento.ENTRADA).mapToInt(Movimiento::getCantidad).sum();
        int salidas = hoy.stream().filter(m -> m.getTipo() == TipoMovimiento.SALIDA).mapToInt(Movimiento::getCantidad).sum();
        int contados = (int) hoy.stream()
                .filter(m -> m.getTipo() == TipoMovimiento.AJUSTE && MOTIVO_CONTEO.equals(m.getMotivo())).count();
        return new ResumenDiaDto(entradas, salidas, hoy.size(), contados);
    }

    private void validar(TipoMovimiento tipo, int cantidad, String motivo) {
        if (tipo != TipoMovimiento.AJUSTE && cantidad < 1) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "La cantidad debe ser al menos 1");
        }
        if (tipo == TipoMovimiento.AJUSTE && (motivo == null || motivo.isBlank())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "El ajuste necesita un motivo");
        }
    }

    private String limpiar(String texto) {
        return texto == null || texto.isBlank() ? null : texto.trim();
    }
}
