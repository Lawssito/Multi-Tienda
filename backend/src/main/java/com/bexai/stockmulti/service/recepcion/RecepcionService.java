package com.bexai.stockmulti.service.recepcion;

import com.bexai.stockmulti.dto.comun.Fechas;
import com.bexai.stockmulti.dto.recepcion.DanadoRequest;
import com.bexai.stockmulti.dto.recepcion.IncidenciaDto;
import com.bexai.stockmulti.dto.recepcion.LecturaRecepcionDto;
import com.bexai.stockmulti.dto.recepcion.LineaRecepcionDto;
import com.bexai.stockmulti.dto.recepcion.RecepcionDto;
import com.bexai.stockmulti.dto.recepcion.TotalesRecepcionDto;
import com.bexai.stockmulti.model.inventario.Producto;
import com.bexai.stockmulti.model.inventario.TipoMovimiento;
import com.bexai.stockmulti.model.recepcion.DecisionRecepcion;
import com.bexai.stockmulti.model.recepcion.Despacho;
import com.bexai.stockmulti.model.recepcion.EstadoRecepcion;
import com.bexai.stockmulti.model.recepcion.Recepcion;
import com.bexai.stockmulti.model.recepcion.RecepcionDetalle;
import com.bexai.stockmulti.model.usuario.Usuario;
import com.bexai.stockmulti.repository.recepcion.RecepcionDetalleRepository;
import com.bexai.stockmulti.repository.recepcion.RecepcionRepository;
import com.bexai.stockmulti.service.inventario.ExistenciasService;
import com.bexai.stockmulti.service.inventario.ProductoService;
import com.bexai.stockmulti.service.sucursal.SucursalService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.Instant;
import java.util.List;

/**
 * SERVICE de recepción de cajas.
 * El operador escanea y marca dañados; el stock NO cambia hasta enviar. Al enviar entran solo
 * las unidades buenas (recibidas - dañadas). Después el encargado decide qué hacer con cada
 * diferencia y marca la recepción como revisada.
 */
@Service
@RequiredArgsConstructor
public class RecepcionService {

    private final RecepcionRepository recepcionRepository;
    private final RecepcionDetalleRepository detalleRepository;
    private final DespachoService despachoService;
    private final ProductoService productoService;
    private final SucursalService sucursalService;
    private final ExistenciasService existencias;

    public Recepcion buscar(Long id) {
        return recepcionRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Recepción " + id + " no encontrada"));
    }

    private RecepcionDetalle detalle(Long detalleId) {
        return detalleRepository.findById(detalleId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Línea " + detalleId + " no encontrada"));
    }

    /** Retoma la recepción en curso de esa caja en la sucursal o crea una nueva copiando lo esperado. */
    @Transactional
    public RecepcionDto iniciar(String codigoDespacho, Long sucursalId, Usuario usuario) {
        Despacho despacho = despachoService.buscarPorCodigo(codigoDespacho);
        if (!despacho.getSucursal().getId().equals(sucursalId)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Esta caja va a " + despacho.getSucursal().getNombre());
        }
        Recepcion r = recepcionRepository
                .findFirstByDespachoIdAndSucursalIdAndEstado(despacho.getId(), sucursalId, EstadoRecepcion.EN_CURSO)
                .orElseGet(() -> {
                    Recepcion nueva = new Recepcion();
                    nueva.setDespacho(despacho);
                    nueva.setSucursal(sucursalService.buscar(sucursalId));
                    nueva.setUsuario(usuario);
                    Recepcion guardada = recepcionRepository.save(nueva);
                    despachoService.detalles(despacho.getId()).forEach(dd -> {
                        RecepcionDetalle d = new RecepcionDetalle();
                        d.setRecepcion(guardada);
                        d.setProducto(dd.getProducto());
                        d.setEsperado(dd.getEsperado());
                        detalleRepository.save(d);
                    });
                    return guardada;
                });
        return dto(r);
    }

    public RecepcionDto obtener(Long id) {
        return dto(buscar(id));
    }

    /** Una lectura del escáner: suma 1 recibida. Si el producto no venía, crea la línea con esperado 0. */
    @Transactional
    public LecturaRecepcionDto recibir(Long recepcionId, String codigoBarras) {
        Recepcion r = buscar(recepcionId);
        exigirEstado(r, EstadoRecepcion.EN_CURSO);
        Producto p = productoService.buscarPorCodigo(codigoBarras);
        var existente = detalleRepository.findByRecepcionIdAndProductoId(recepcionId, p.getId());
        RecepcionDetalle d = existente.orElseGet(() -> {
            RecepcionDetalle nuevo = new RecepcionDetalle();
            nuevo.setRecepcion(r);
            nuevo.setProducto(p);
            return nuevo;
        });
        d.setRecibido(d.getRecibido() + 1);
        return new LecturaRecepcionDto(LineaRecepcionDto.from(detalleRepository.save(d)), existente.isEmpty());
    }

    /** Fija las recibidas de un producto. Si no venía en la caja y queda en 0, la línea se elimina. */
    @Transactional
    public RecepcionDto fijarRecibido(Long recepcionId, Long productoId, int cantidad) {
        Recepcion r = buscar(recepcionId);
        exigirEstado(r, EstadoRecepcion.EN_CURSO);
        RecepcionDetalle d = detalleRepository.findByRecepcionIdAndProductoId(recepcionId, productoId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "El producto no está en esta recepción"));
        if (cantidad == 0 && d.getEsperado() == 0) {
            detalleRepository.delete(d);
        } else {
            d.setRecibido(cantidad);
            if (d.getDanado() > cantidad) {
                d.setDanado(cantidad);
            }
            if (d.getDanado() == 0) {
                d.setMotivoDanado(null);
                d.setNota(null);
            }
            detalleRepository.save(d);
        }
        return dto(r);
    }

    @Transactional
    public LineaRecepcionDto marcarDanado(Long detalleId, DanadoRequest req) {
        RecepcionDetalle d = detalle(detalleId);
        exigirEstado(d.getRecepcion(), EstadoRecepcion.EN_CURSO);
        if (req.cantidad() > d.getRecibido()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Máximo " + d.getRecibido() + " (las recibidas)");
        }
        if (req.cantidad() > 0 && (req.motivo() == null || req.motivo().isBlank())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Elige un motivo");
        }
        d.setDanado(req.cantidad());
        d.setMotivoDanado(req.cantidad() > 0 ? req.motivo().trim() : null);
        d.setNota(req.cantidad() > 0 && req.nota() != null && !req.nota().isBlank() ? req.nota().trim() : null);
        return LineaRecepcionDto.from(detalleRepository.save(d));
    }

    /** Envía la recepción: las unidades buenas entran al stock como ENTRADA "Recepción DSP-XXXX". */
    @Transactional
    public RecepcionDto enviar(Long id, Usuario usuario) {
        Recepcion r = buscar(id);
        exigirEstado(r, EstadoRecepcion.EN_CURSO);
        String motivo = "Recepción " + r.getDespacho().getCodigo();
        detalleRepository.findByRecepcionIdOrderByProductoNombre(id).stream()
                .filter(d -> d.buenas() > 0)
                .forEach(d -> existencias.registrar(d.getProducto(), r.getSucursal(), usuario,
                        TipoMovimiento.ENTRADA, d.buenas(), motivo));
        r.setEstado(EstadoRecepcion.ENVIADA);
        r.setFechaEnvio(Instant.now());
        return dto(recepcionRepository.save(r));
    }

    public List<RecepcionDto> listar(Long sucursalId, EstadoRecepcion estado) {
        List<Recepcion> lista = sucursalId == null
                ? recepcionRepository.findByEstadoOrderByFechaEnvioDesc(estado)
                : recepcionRepository.findBySucursalIdAndEstadoOrderByFechaEnvioDesc(sucursalId, estado);
        return lista.stream().map(this::dto).toList();
    }

    /**
     * Decisión del encargado para una línea.
     * LIBERAR: los dañados entran al stock (si después cambia de opinión, se sacan).
     * DEVOLVER en un sobrante: esas unidades salen del stock (si cambia, vuelven a entrar).
     */
    @Transactional
    public LineaRecepcionDto decidir(Long detalleId, DecisionRecepcion decision, Usuario encargado) {
        RecepcionDetalle d = detalle(detalleId);
        Recepcion r = d.getRecepcion();
        exigirEstado(r, EstadoRecepcion.ENVIADA);
        String codigo = r.getDespacho().getCodigo();

        boolean liberaba = d.getDecision() == DecisionRecepcion.LIBERAR;
        boolean liberara = decision == DecisionRecepcion.LIBERAR;
        if (d.getDanado() > 0 && liberaba != liberara) {
            existencias.registrar(d.getProducto(), r.getSucursal(), encargado,
                    liberara ? TipoMovimiento.ENTRADA : TipoMovimiento.SALIDA, d.getDanado(),
                    (liberara ? "Dañados liberados · " : "Liberación deshecha · ") + codigo);
        }

        boolean devolvia = d.getDecision() == DecisionRecepcion.DEVOLVER;
        boolean devolvera = decision == DecisionRecepcion.DEVOLVER;
        if (d.getDanado() == 0 && d.sobran() > 0 && devolvia != devolvera) {
            existencias.registrar(d.getProducto(), r.getSucursal(), encargado,
                    devolvera ? TipoMovimiento.SALIDA : TipoMovimiento.ENTRADA, d.sobran(),
                    (devolvera ? "Sobrante devuelto · " : "Devolución deshecha · ") + codigo);
        }

        d.setDecision(decision);
        return LineaRecepcionDto.from(detalleRepository.save(d));
    }

    /** Marca la recepción como revisada. Solo si cada línea con problema tiene una decisión. */
    @Transactional
    public RecepcionDto marcarRevisada(Long id) {
        Recepcion r = buscar(id);
        exigirEstado(r, EstadoRecepcion.ENVIADA);
        boolean faltaDecidir = detalleRepository.findByRecepcionIdOrderByProductoNombre(id).stream()
                .anyMatch(d -> d.conProblema() && d.getDecision() == null);
        if (faltaDecidir) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Falta decidir qué hacer con alguna diferencia");
        }
        r.setEstado(EstadoRecepcion.REVISADA);
        return dto(recepcionRepository.save(r));
    }

    public List<IncidenciaDto> incidencias() {
        return detalleRepository.incidencias().stream().limit(200).map(IncidenciaDto::from).toList();
    }

    private void exigirEstado(Recepcion r, EstadoRecepcion esperado) {
        if (r.getEstado() != esperado) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "La recepción está " + r.getEstado() + " (se esperaba " + esperado + ")");
        }
    }

    private RecepcionDto dto(Recepcion r) {
        List<LineaRecepcionDto> lineas = detalleRepository.findByRecepcionIdOrderByProductoNombre(r.getId())
                .stream().map(LineaRecepcionDto::from).toList();
        Despacho d = r.getDespacho();
        return new RecepcionDto(r.getId(), d.getId(), d.getCodigo(), d.getProveedor(), d.getGuia(),
                r.getSucursal().getId(), r.getEstado(), Fechas.ms(r.getFechaInicio()), Fechas.ms(r.getFechaEnvio()),
                TotalesRecepcionDto.de(lineas), lineas);
    }
}
