package com.bexai.stockmulti.service.recepcion;

import com.bexai.stockmulti.dto.comun.Fechas;
import com.bexai.stockmulti.dto.recepcion.DespachoDto;
import com.bexai.stockmulti.dto.recepcion.DespachoRequest;
import com.bexai.stockmulti.dto.recepcion.LineaDespachoDto;
import com.bexai.stockmulti.model.inventario.Producto;
import com.bexai.stockmulti.model.recepcion.Despacho;
import com.bexai.stockmulti.model.recepcion.DespachoDetalle;
import com.bexai.stockmulti.model.sucursal.Sucursal;
import com.bexai.stockmulti.repository.recepcion.DespachoDetalleRepository;
import com.bexai.stockmulti.repository.recepcion.DespachoRepository;
import com.bexai.stockmulti.service.inventario.ProductoService;
import com.bexai.stockmulti.service.sucursal.SucursalService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

/** SERVICE de despachos (cajas que llegan a una sucursal). */
@Service
@RequiredArgsConstructor
public class DespachoService {

    private final DespachoRepository despachoRepository;
    private final DespachoDetalleRepository detalleRepository;
    private final SucursalService sucursalService;
    private final ProductoService productoService;

    public Despacho buscarPorCodigo(String codigo) {
        return despachoRepository.findByCodigoIgnoreCase(codigo.trim())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "No existe el despacho " + codigo));
    }

    public DespachoDto porCodigo(String codigo) {
        return dto(buscarPorCodigo(codigo));
    }

    /** Despachos aún no recibidos (de una sucursal o de todas si sucursalId es null). */
    public List<DespachoDto> pendientes(Long sucursalId) {
        return despachoRepository.pendientes(sucursalId).stream().map(this::dto).toList();
    }

    @Transactional
    public DespachoDto crear(DespachoRequest req) {
        Sucursal sucursal = sucursalService.buscar(req.sucursalId());
        Despacho d = nuevo(sucursal, req.proveedor(), req.guia());
        req.lineas().forEach(l -> agregarLinea(d, productoService.buscar(l.productoId()), l.esperado()));
        return dto(d);
    }

    /** Crea un despacho de un solo producto (al aprobar una reposición o desde una alerta). */
    @Transactional
    public Despacho crearSimple(Sucursal sucursal, Producto producto, int cantidad, String proveedor) {
        Despacho d = nuevo(sucursal, proveedor == null || proveedor.isBlank() ? "Proveedor" : proveedor, null);
        agregarLinea(d, producto, cantidad);
        return d;
    }

    public List<DespachoDetalle> detalles(Long despachoId) {
        return detalleRepository.findByDespachoId(despachoId);
    }

    private Despacho nuevo(Sucursal sucursal, String proveedor, String guia) {
        Despacho d = new Despacho();
        d.setCodigo(siguienteCodigo());
        d.setProveedor(proveedor.trim());
        d.setGuia(guia == null || guia.isBlank() ? null : guia.trim());
        d.setSucursal(sucursal);
        return despachoRepository.save(d);
    }

    private void agregarLinea(Despacho d, Producto p, int esperado) {
        DespachoDetalle det = new DespachoDetalle();
        det.setDespacho(d);
        det.setProducto(p);
        det.setEsperado(esperado);
        detalleRepository.save(det);
    }

    /** DSP-0042 -> DSP-0043 */
    private String siguienteCodigo() {
        int ultimo = despachoRepository.findFirstByOrderByCodigoDesc()
                .map(d -> d.getCodigo().replaceAll("\\D", ""))
                .filter(s -> !s.isEmpty())
                .map(Integer::parseInt)
                .orElse(0);
        return String.format("DSP-%04d", ultimo + 1);
    }

    public DespachoDto dto(Despacho d) {
        List<LineaDespachoDto> lineas = detalles(d.getId()).stream()
                .map(x -> new LineaDespachoDto(x.getProducto().getId(), x.getProducto().getNombre(),
                        x.getProducto().getCodigoBarras(), x.getEsperado()))
                .toList();
        return new DespachoDto(d.getId(), d.getCodigo(), d.getProveedor(), d.getGuia(), d.getSucursal().getId(),
                d.getSucursal().getNombre(), Fechas.ms(d.getFechaCreacion()), lineas.size(),
                lineas.stream().mapToInt(LineaDespachoDto::esperado).sum(), lineas);
    }
}
