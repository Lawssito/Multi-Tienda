package com.bexai.stockmulti.service.sucursal;

import com.bexai.stockmulti.model.sucursal.Sucursal;
import com.bexai.stockmulti.repository.sucursal.SucursalRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

/**
 * SERVICE: lógica de negocio. El controller no toca la base directamente,
 * le pide las cosas al service, y el service usa el repository.
 */
@Service
@RequiredArgsConstructor   // Lombok: constructor con los campos final (inyección de dependencias)
public class SucursalService {

    private final SucursalRepository repository;

    public List<Sucursal> listar(boolean soloActivas) {
        return soloActivas ? repository.findByActivaTrue() : repository.findAll();
    }

    public Sucursal buscar(Long id) {
        return repository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Sucursal " + id + " no encontrada"));
    }

    public Sucursal crear(Sucursal sucursal) {
        if (repository.existsByNombreIgnoreCase(sucursal.getNombre())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Ya existe una sucursal con el nombre " + sucursal.getNombre());
        }
        sucursal.setId(null);   // el id lo asigna la base de datos
        return repository.save(sucursal);
    }

    public Sucursal actualizar(Long id, Sucursal datos) {
        Sucursal sucursal = buscar(id);   // lanza 404 si no existe
        sucursal.setNombre(datos.getNombre());
        sucursal.setDireccion(datos.getDireccion());
        sucursal.setActiva(datos.isActiva());
        return repository.save(sucursal);
    }

    // Gerencia activa o desactiva una sucursal sin borrarla
    public Sucursal cambiarEstado(Long id, boolean activa) {
        Sucursal sucursal = buscar(id);
        sucursal.setActiva(activa);
        return repository.save(sucursal);
    }

    public void eliminar(Long id) {
        repository.delete(buscar(id));
    }
}
