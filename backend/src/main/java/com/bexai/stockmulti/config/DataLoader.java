package com.bexai.stockmulti.config;

import com.bexai.stockmulti.model.inventario.Producto;
import com.bexai.stockmulti.model.inventario.StockSucursal;
import com.bexai.stockmulti.model.recepcion.Despacho;
import com.bexai.stockmulti.model.recepcion.DespachoDetalle;
import com.bexai.stockmulti.model.sucursal.Sucursal;
import com.bexai.stockmulti.model.usuario.Rol;
import com.bexai.stockmulti.model.usuario.Usuario;
import com.bexai.stockmulti.repository.inventario.ProductoRepository;
import com.bexai.stockmulti.repository.inventario.StockSucursalRepository;
import com.bexai.stockmulti.repository.recepcion.DespachoDetalleRepository;
import com.bexai.stockmulti.repository.recepcion.DespachoRepository;
import com.bexai.stockmulti.repository.sucursal.SucursalRepository;
import com.bexai.stockmulti.repository.usuario.UsuarioRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;

/**
 * Carga datos de prueba al arrancar (solo lo que todavía no existe).
 * Son las mismas sucursales, cuentas demo, productos y despachos que usa la app, más un administrador.
 * Así cualquier PC (o Render) parte con los mismos datos.
 */
@Component
@RequiredArgsConstructor
public class DataLoader implements CommandLineRunner {

    private static final String CLAVE_DEMO = "opedemo123";

    private final SucursalRepository sucursalRepository;
    private final UsuarioRepository usuarioRepository;
    private final PasswordEncoder passwordEncoder;
    private final ProductoRepository productoRepository;
    private final StockSucursalRepository stockRepository;
    private final DespachoRepository despachoRepository;
    private final DespachoDetalleRepository despachoDetalleRepository;

    @Override
    public void run(String... args) {
        // Cada sucursal se crea solo si no existe una con ese nombre
        Sucursal centro = sucursal("Sucursal Centro", "Av. Libertador Bernardo O'Higgins 1020, Santiago");
        Sucursal norte = sucursal("Sucursal Norte", "Av. Recoleta 450, Recoleta");
        Sucursal bodega = sucursal("Bodega Central", "Av. Las Industrias 880, San Joaquín");

        // Cada cuenta demo se crea solo si su correo no existe
        crear("Administrador Demo", "admin@stockmulti.com", Rol.ADMINISTRADOR, null);
        crear("Operador Demo", "operador@stockmulti.com", Rol.OPERADOR, null);
        crear("Encargado Demo", "encargado@stockmulti.com", Rol.ENCARGADO, centro);
        crear("Encargado Norte", "encargado.norte@stockmulti.com", Rol.ENCARGADO, norte);
        crear("Gerencia Demo", "gerencia@stockmulti.com", Rol.GERENCIA, null);

        // Productos: solo la primera vez (si el catálogo está vacío) para no pisar cambios hechos desde la app
        if (productoRepository.count() == 0) {
            List<Sucursal> sucursales = List.of(centro, norte, bodega);
            producto("Cuaderno universitario 100 hojas", "7800000000016", "Papelería", 20, 48, sucursales);
            producto("Lápiz grafito HB", "7800000000023", "Librería", 40, 120, sucursales);
            producto("Resma de papel carta 500 hojas", "7800000000030", "Papelería", 15, 30, sucursales);
            producto("Café Tostado Grano 500g", "7800000000047", "Abarrotes", 10, 4, sucursales);
            producto("Aceite Maravilla 1L", "7800000000054", "Abarrotes", 20, 0, sucursales);
            producto("Detergente Líquido 3L", "7800000000061", "Limpieza", 12, 3, sucursales);
            producto("Arroz Grado 1 1kg", "7800000000078", "Abarrotes", 25, 65, sucursales);
            producto("Leche Entera 1L", "7800000000085", "Lácteos", 20, 0, sucursales);
            producto("Jabón Líquido Antibacterial 500ml", "7800000000092", "Limpieza", 10, 15, sucursales);
            producto("Pegamento en barra", "7800000000108", "Papelería", 15, 20, sucursales);
            producto("Corrector líquido", "7800000000115", "Papelería", 10, 13, sucursales);
            producto("Goma de borrar", "7800000000122", "Papelería", 10, 0, sucursales);
        }

        // Despachos de ejemplo hacia Sucursal Centro (los QR que se escanean en Recepción)
        despacho("DSP-0042", "Distribuidora Andes", "18452", centro, Map.of(
                "7800000000016", 24, "7800000000023", 48, "7800000000108", 24,
                "7800000000115", 12, "7800000000122", 12));
        despacho("DSP-0043", "Papelera del Sur", "20931", centro, Map.of(
                "7800000000030", 10, "7800000000078", 20));
    }

    /** Crea el producto y reparte su stock: la mitad a la primera sucursal, un tercio a la segunda y el resto a la última. */
    private void producto(String nombre, String codigo, String categoria, int minimo, int total, List<Sucursal> sucursales) {
        Producto p = productoRepository.save(new Producto(null, nombre, codigo, categoria, minimo));
        int primera = total / 2;
        int segunda = total / 3;
        int[] cantidades = {primera, segunda, total - primera - segunda};
        for (int i = 0; i < sucursales.size(); i++) {
            stockRepository.save(new StockSucursal(p, sucursales.get(i), cantidades[i]));
        }
    }

    private void despacho(String codigo, String proveedor, String guia, Sucursal destino, Map<String, Integer> lineas) {
        if (despachoRepository.findByCodigoIgnoreCase(codigo).isPresent()) {
            return;
        }
        Despacho d = new Despacho();
        d.setCodigo(codigo);
        d.setProveedor(proveedor);
        d.setGuia(guia);
        d.setSucursal(destino);
        Despacho guardado = despachoRepository.save(d);
        lineas.forEach((codigoBarras, cantidad) -> productoRepository.findByCodigoBarras(codigoBarras).ifPresent(p -> {
            DespachoDetalle det = new DespachoDetalle();
            det.setDespacho(guardado);
            det.setProducto(p);
            det.setEsperado(cantidad);
            despachoDetalleRepository.save(det);
        }));
    }

    private Sucursal sucursal(String nombre, String direccion) {
        return sucursalRepository.findByNombreIgnoreCase(nombre)
                .orElseGet(() -> sucursalRepository.save(new Sucursal(null, nombre, direccion, true)));
    }

    private void crear(String nombre, String email, Rol rol, Sucursal sucursal) {
        if (usuarioRepository.existsByEmailIgnoreCase(email)) {
            return;
        }
        Usuario u = new Usuario();
        u.setNombre(nombre);
        u.setEmail(email);
        u.setPasswordHash(passwordEncoder.encode(CLAVE_DEMO));
        u.setRol(rol);
        u.setSucursal(sucursal);
        u.setAprobado(true);
        u.setActivo(true);
        usuarioRepository.save(u);
    }
}
