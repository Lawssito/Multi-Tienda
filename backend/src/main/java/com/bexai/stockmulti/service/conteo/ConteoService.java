package com.bexai.stockmulti.service.conteo;

import com.bexai.stockmulti.dto.comun.Fechas;
import com.bexai.stockmulti.dto.conteo.ContarRequest;
import com.bexai.stockmulti.dto.conteo.ConteoDto;
import com.bexai.stockmulti.dto.conteo.DescalceDto;
import com.bexai.stockmulti.dto.conteo.LineaConteoDto;
import com.bexai.stockmulti.model.conteo.Conteo;
import com.bexai.stockmulti.model.conteo.ConteoDetalle;
import com.bexai.stockmulti.model.conteo.EstadoConteo;
import com.bexai.stockmulti.model.inventario.TipoMovimiento;
import com.bexai.stockmulti.model.sucursal.Sucursal;
import com.bexai.stockmulti.model.usuario.Usuario;
import com.bexai.stockmulti.repository.conteo.ConteoDetalleRepository;
import com.bexai.stockmulti.repository.conteo.ConteoRepository;
import com.bexai.stockmulti.repository.inventario.ProductoRepository;
import com.bexai.stockmulti.service.inventario.ExistenciasService;
import com.bexai.stockmulti.service.inventario.MovimientoService;
import com.bexai.stockmulti.service.sucursal.SucursalService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.Instant;
import java.util.List;

/**
 * SERVICE de conteos masivos.
 * El operador inicia (se congela el stock de cada producto), cuenta y envía.
 * El stock NO cambia al enviar: cambia solo cuando el encargado APRUEBA.
 */
@Service
@RequiredArgsConstructor
public class ConteoService {

    private final ConteoRepository conteoRepository;
    private final ConteoDetalleRepository detalleRepository;
    private final ProductoRepository productoRepository;
    private final SucursalService sucursalService;
    private final ExistenciasService existencias;

    public Conteo buscar(Long id) {
        return conteoRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Conteo " + id + " no encontrado"));
    }

    /** Retoma el conteo en curso de la sucursal o crea uno nuevo con el stock congelado. */
    @Transactional
    public ConteoDto iniciar(Long sucursalId, Usuario usuario) {
        Sucursal sucursal = sucursalService.buscar(sucursalId);
        Conteo conteo = conteoRepository.findFirstBySucursalIdAndEstado(sucursalId, EstadoConteo.EN_CURSO)
                .orElseGet(() -> {
                    Conteo nuevo = new Conteo();
                    nuevo.setSucursal(sucursal);
                    nuevo.setUsuario(usuario);
                    Conteo guardado = conteoRepository.save(nuevo);
                    productoRepository.findAll().forEach(p -> {
                        ConteoDetalle d = new ConteoDetalle();
                        d.setConteo(guardado);
                        d.setProducto(p);
                        d.setSistema(existencias.cantidad(p.getId(), sucursalId));   // foto del stock
                        detalleRepository.save(d);
                    });
                    return guardado;
                });
        return dto(conteo);
    }

    public ConteoDto obtener(Long id) {
        return dto(buscar(id));
    }

    public List<ConteoDto> listar(Long sucursalId, EstadoConteo estado) {
        List<Conteo> conteos = sucursalId == null
                ? conteoRepository.findByEstadoOrderByFechaEnvioDesc(estado)
                : conteoRepository.findBySucursalIdAndEstadoOrderByFechaEnvioDesc(sucursalId, estado);
        return conteos.stream().map(this::dto).toList();
    }

    /** Último conteo enviado de la sucursal (para el banner del operador). 404 si no hay. */
    public ConteoDto ultimo(Long sucursalId) {
        return conteoRepository.findFirstBySucursalIdAndEstadoNotOrderByFechaEnvioDesc(sucursalId, EstadoConteo.EN_CURSO)
                .map(this::dto)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "La sucursal no tiene conteos enviados"));
    }

    @Transactional
    public LineaConteoDto contar(Long conteoId, Long productoId, ContarRequest req) {
        exigirEstado(buscar(conteoId), EstadoConteo.EN_CURSO);
        ConteoDetalle d = detalleRepository.findByConteoIdAndProductoId(conteoId, productoId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "El producto no está en este conteo"));
        d.setContado(req.contado());
        d.setRecontar(req.recontar());
        d.setActualizado(Instant.now());
        return LineaConteoDto.from(detalleRepository.save(d));
    }

    @Transactional
    public ConteoDto enviar(Long id) {
        Conteo c = buscar(id);
        exigirEstado(c, EstadoConteo.EN_CURSO);
        c.setEstado(EstadoConteo.ENVIADO);
        c.setFechaEnvio(Instant.now());
        return dto(conteoRepository.save(c));
    }

    /**
     * El encargado aprueba: por cada producto contado con diferencia se registra un AJUSTE
     * "Conteo masivo" que deja el stock igual a lo contado. Todo en una sola transacción.
     */
    @Transactional
    public ConteoDto aprobar(Long id, Usuario encargado) {
        Conteo c = buscar(id);
        exigirEstado(c, EstadoConteo.ENVIADO);   // evita aplicar los ajustes dos veces
        detalleRepository.findByConteoIdOrderByProductoNombre(id).stream()
                .filter(d -> d.getContado() != null && !d.getContado().equals(d.getSistema()))
                .forEach(d -> existencias.registrar(d.getProducto(), c.getSucursal(), encargado,
                        TipoMovimiento.AJUSTE, d.getContado(), MovimientoService.MOTIVO_CONTEO));
        c.setEstado(EstadoConteo.APROBADO);
        return dto(conteoRepository.save(c));
    }

    @Transactional
    public ConteoDto rechazar(Long id) {
        Conteo c = buscar(id);
        exigirEstado(c, EstadoConteo.ENVIADO);
        c.setEstado(EstadoConteo.RECHAZADO);
        return dto(conteoRepository.save(c));
    }

    public List<DescalceDto> descalces() {
        return detalleRepository.descalces().stream().limit(100).map(DescalceDto::from).toList();
    }

    private void exigirEstado(Conteo c, EstadoConteo esperado) {
        if (c.getEstado() != esperado) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "El conteo está " + c.getEstado() + " (se esperaba " + esperado + ")");
        }
    }

    private ConteoDto dto(Conteo c) {
        List<LineaConteoDto> lineas = detalleRepository.findByConteoIdOrderByProductoNombre(c.getId())
                .stream().map(LineaConteoDto::from).toList();
        int contados = (int) lineas.stream().filter(l -> l.contado() != null).count();
        return new ConteoDto(c.getId(), c.getSucursal().getId(), c.getSucursal().getNombre(), c.getEstado(),
                Fechas.ms(c.getFechaInicio()), Fechas.ms(c.getFechaEnvio()),
                c.getUsuario() != null ? c.getUsuario().getNombre() : null, lineas.size(), contados, lineas);
    }
}
