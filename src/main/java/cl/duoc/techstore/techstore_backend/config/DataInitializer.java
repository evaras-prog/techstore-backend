package cl.duoc.techstore.techstore_backend.config;

import cl.duoc.techstore.techstore_backend.model.Categoria;
import cl.duoc.techstore.techstore_backend.model.Producto;
import cl.duoc.techstore.techstore_backend.model.Rol;
import cl.duoc.techstore.techstore_backend.model.Usuario;
import cl.duoc.techstore.techstore_backend.repository.CategoriaRepository;
import cl.duoc.techstore.techstore_backend.repository.ProductoRepository;
import cl.duoc.techstore.techstore_backend.repository.UsuarioRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class DataInitializer implements CommandLineRunner {

    private final UsuarioRepository usuarioRepository;
    private final CategoriaRepository categoriaRepository;
    private final ProductoRepository productoRepository;
    private final PasswordEncoder passwordEncoder;

    @Override
    public void run(String... args) {
        crearSiNoExiste("Administrador", "admin@techstore.cl", "admin123", Rol.ADMIN);
        crearSiNoExiste("Vendedor", "vendedor@techstore.cl", "vendedor123", Rol.VENDEDOR);
        cargarProductosDeEjemplo();
    }

    private void crearSiNoExiste(String nombre, String email, String password, Rol rol) {
        if (!usuarioRepository.existsByEmail(email)) {
            usuarioRepository.save(
                    new Usuario(null, nombre, email, passwordEncoder.encode(password), rol));
        }
    }

    private void cargarProductosDeEjemplo() {
        if (productoRepository.count() > 0) {
            return;
        }
        Categoria computacion = obtenerCategoria("Computación");
        Categoria telefonia = obtenerCategoria("Telefonía");
        Categoria accesorios = obtenerCategoria("Accesorios");
        Categoria tablets = obtenerCategoria("Tablets");
        Categoria monitores = obtenerCategoria("Monitores");

        guardarProducto("TEC001", "Laptop Ultrabook Pro",
                "Notebook liviano para estudio, desarrollo y productividad. Intel Core i7, 16 GB RAM y SSD 512 GB.",
                899990, 8, 3, computacion, "/img/laptop.jpg", 0);
        guardarProducto("TEC002", "Smartphone Galaxy X",
                "Smartphone 5G con pantalla AMOLED de 6.7 pulgadas y 128 GB de almacenamiento.",
                499990, 12, 4, telefonia, "/img/smartphone.jpg", 0);
        guardarProducto("TEC003", "Audífonos Noise Pro",
                "Audífonos Bluetooth con cancelación activa de ruido y autonomía aproximada de 30 horas.",
                129990, 4, 5, accesorios, "/img/audifonos.jpg", 99990);
        guardarProducto("TEC004", "Tablet ProPad 11",
                "Tablet de 11 pulgadas, 256 GB, WiFi 6 y compatibilidad con stylus.",
                349990, 6, 2, tablets, "/img/tablet.jpg", 0);
        guardarProducto("TEC005", "Monitor Vision 27",
                "Monitor IPS Full HD de 27 pulgadas, 100 Hz y diseño de bordes delgados.",
                189990, 7, 2, monitores, "/img/monitor.jpg", 0);
        guardarProducto("TEC006", "Teclado Mechanical K",
                "Teclado mecánico RGB con switches táctiles y conexión USB-C.",
                79990, 15, 5, accesorios, "/img/teclado.jpg", 59990);
    }

    private Categoria obtenerCategoria(String nombre) {
        return categoriaRepository.findFirstByNombre(nombre)
                .orElseGet(() -> categoriaRepository.save(new Categoria(null, nombre)));
    }

    private void guardarProducto(String codigo, String nombre, String descripcion,
                                 int precio, int stock, int stockCritico,
                                 Categoria categoria, String imagen, int precioOferta) {
        Producto producto = new Producto();
        producto.setCodigo(codigo);
        producto.setNombre(nombre);
        producto.setDescripcion(descripcion);
        producto.setPrecio(precio);
        producto.setStock(stock);
        producto.setStockCritico(stockCritico);
        producto.setCategoria(categoria);
        producto.setImagen(imagen);
        producto.setOferta(precioOferta > 0);
        producto.setPrecioOferta(precioOferta);
        productoRepository.save(producto);
    }
}