package com.bexai.stockmulti.service.reposicion;

import com.bexai.stockmulti.dto.reposicion.AprobarReposicionRequest;
import com.bexai.stockmulti.dto.reposicion.ReposicionDto;
import com.bexai.stockmulti.dto.reposicion.ReposicionRequest;
import com.bexai.stockmulti.model.reposicion.EstadoReposicion;
import com.bexai.stockmulti.model.reposicion.Reposicion;
import com.bexai.stockmulti.model.usuario.Usuario;
import com.bexai.stockmulti.repository.reposicion.ReposicionRepository;
import com.bexai.stockmulti.service.inventario.ProductoService;
import com.bexai.stockmulti.service.recepcion.DespachoService;
import com.bexai.stockmulti.service.sucursal.SucursalService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

/** SERVICE de reposiciones: el encargado las declara y gerencia las aprueba o rechaza. */
@Service
@RequiredArgsConstructor
public class ReposicionService {

    private final ReposicionRepository reposicionRepository;
    private final SucursalService sucursalService;
    private final ProductoService productoService;
    private final DespachoService despachoService;

    public Reposicion buscar(Long id) {
        return reposicionRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Reposición " + id + " no encontrada"));
    }

    public List<ReposicionDto> listar(Long sucursalId, EstadoReposicion estado) {
        return reposicionRepository.buscar(sucursalId, estado).stream().map(ReposicionDto::from).toList();
    }

    @Transactional
    public ReposicionDto crear(ReposicionRequest req, Usuario encargado) {
        Reposicion r = new Reposicion();
        r.setSucursal(sucursalService.buscar(req.sucursalId()));
        r.setProducto(productoService.buscar(req.productoId()));
        r.setUsuario(encargado);
        r.setCantidad(req.cantidad());
        r.setUrgente(req.urgente());
        r.setNota(req.nota() == null || req.nota().isBlank() ? null : req.nota().trim());
        return ReposicionDto.from(reposicionRepository.save(r));
    }

    /** Aprueba y genera el despacho que el operador recibirá en esa sucursal. */
    @Transactional
    public ReposicionDto aprobar(Long id, AprobarReposicionRequest req) {
        Reposicion r = pendiente(id);
        var despacho = despachoService.crearSimple(r.getSucursal(), r.getProducto(), req.cantidad(), req.proveedor());
        r.setEstado(EstadoReposicion.APROBADA);
        r.setDespachoCodigo(despacho.getCodigo());
        return ReposicionDto.from(reposicionRepository.save(r));
    }

    @Transactional
    public ReposicionDto rechazar(Long id, String motivo) {
        Reposicion r = pendiente(id);
        r.setEstado(EstadoReposicion.RECHAZADA);
        r.setMotivoRechazo(motivo.trim());
        return ReposicionDto.from(reposicionRepository.save(r));
    }

    /** El encargado quita de su historial una reposición ya resuelta (las pendientes no). */
    @Transactional
    public void eliminar(Long id) {
        Reposicion r = buscar(id);
        if (r.getEstado() == EstadoReposicion.PENDIENTE) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Una reposición pendiente no se puede eliminar");
        }
        reposicionRepository.delete(r);
    }

    private Reposicion pendiente(Long id) {
        Reposicion r = buscar(id);
        if (r.getEstado() != EstadoReposicion.PENDIENTE) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "La reposición ya fue " + r.getEstado());
        }
        return r;
    }
}
