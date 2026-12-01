package cl.duoc.techstore.techstore_backend.service;

import cl.duoc.techstore.techstore_backend.dto.BoletaRequest;
import cl.duoc.techstore.techstore_backend.dto.BoletaResponse;
import cl.duoc.techstore.techstore_backend.exception.ConflictoException;
import cl.duoc.techstore.techstore_backend.exception.RecursoNoEncontradoException;
import cl.duoc.techstore.techstore_backend.model.Boleta;
import cl.duoc.techstore.techstore_backend.model.Producto;
import cl.duoc.techstore.techstore_backend.model.Usuario;
import cl.duoc.techstore.techstore_backend.model.Rol;
import cl.duoc.techstore.techstore_backend.repository.BoletaRepository;
import cl.duoc.techstore.techstore_backend.repository.ProductoRepository;
import cl.duoc.techstore.techstore_backend.repository.UsuarioRepository;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.InOrder;
import org.mockito.junit.jupiter.MockitoExtension;

import org.springframework.test.util.ReflectionTestUtils;

import java.util.Collections;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class BoletaServiceTest {

    private static final String EMAIL =
            "cliente@example.test";

    @Mock
    private BoletaRepository boletaRepository;

    @Mock
    private ProductoRepository productoRepository;

    @Mock
    private UsuarioRepository usuarioRepository;

    @InjectMocks
    private BoletaService boletaService;

    private Usuario cliente;

    @BeforeEach
    void configurar() {

        cliente = new Usuario();
        cliente.setId(10L);
        cliente.setNombre("Cliente Prueba");
        cliente.setEmail(EMAIL);
        cliente.setRol(Rol.CLIENTE);
    }

    private Producto producto(
            Long id,
            String nombre,
            int precio,
            int stock) {

        Producto producto = new Producto();

        producto.setId(id);
        producto.setCodigo("TEST-" + id);
        producto.setNombre(nombre);
        producto.setPrecio(precio);
        producto.setStock(stock);
        producto.setOferta(false);
        producto.setPrecioOferta(0);

        return producto;
    }

    private BoletaRequest compra(
            BoletaRequest.DetalleRequest... detalles) {

        return new BoletaRequest(List.of(detalles));
    }

    private BoletaRequest.DetalleRequest detalle(
            Long productoId,
            Integer cantidad) {

        return new BoletaRequest.DetalleRequest(
                productoId,
                cantidad
        );
    }

    private void prepararCliente() {

        when(usuarioRepository.findByEmail(EMAIL))
                .thenReturn(Optional.of(cliente));
    }

    private void prepararProducto(Producto producto) {

        when(productoRepository.findByIdParaCompra(producto.getId()))
                .thenReturn(Optional.of(producto));
    }

    private void prepararPersistencia() {

        when(boletaRepository.saveAndFlush(any(Boleta.class)))
                .thenAnswer(invocacion -> {

                    Boleta boleta = invocacion.getArgument(0);

                    ReflectionTestUtils.setField(
                            boleta,
                            "id",
                            100L
                    );

                    return boleta;
                });
    }

    @Test
    void registrarCompraConPrecioNormal() {

        Producto producto = producto(
                1L, "Laptop", 100000, 5
        );

        prepararCliente();
        prepararProducto(producto);
        prepararPersistencia();

        BoletaResponse respuesta = boletaService.crear(
                compra(detalle(1L, 2)),
                EMAIL
        );

        assertEquals(100L, respuesta.id());
        assertEquals(cliente.getId(), respuesta.usuarioId());
        assertEquals(EMAIL, respuesta.usuarioEmail());
        assertEquals(200000L, respuesta.total());
        assertEquals(3, producto.getStock());
        assertEquals(1, respuesta.detalles().size());
        assertEquals(2, respuesta.detalles().get(0).cantidad());
        assertEquals(100000, respuesta.detalles().get(0).precioUnitario());

        verify(boletaRepository)
                .saveAndFlush(any(Boleta.class));
    }

    @Test
    void aplicarPrecioDeOferta() {

        Producto producto = producto(
                1L, "Audifonos", 129990, 4
        );

        producto.setOferta(true);
        producto.setPrecioOferta(99990);

        prepararCliente();
        prepararProducto(producto);
        prepararPersistencia();

        BoletaResponse respuesta = boletaService.crear(
                compra(detalle(1L, 2)),
                EMAIL
        );

        assertEquals(199980L, respuesta.total());
        assertEquals(99990, respuesta.detalles().get(0).precioUnitario());
        assertEquals(199980L, respuesta.detalles().get(0).subtotal());
        assertEquals(2, producto.getStock());
    }

    @Test
    void calcularTotalDeVariosProductos() {

        Producto audifonos = producto(
                1L, "Audifonos", 99990, 4
        );

        Producto teclado = producto(
                2L, "Teclado", 59990, 15
        );

        prepararCliente();
        prepararProducto(audifonos);
        prepararProducto(teclado);
        prepararPersistencia();

        BoletaResponse respuesta = boletaService.crear(
                compra(
                        detalle(2L, 1),
                        detalle(1L, 2)
                ),
                EMAIL
        );

        assertEquals(259970L, respuesta.total());
        assertEquals(2, respuesta.detalles().size());
        assertEquals(2, audifonos.getStock());
        assertEquals(14, teclado.getStock());

        InOrder orden = inOrder(productoRepository);

        orden.verify(productoRepository)
                .findByIdParaCompra(1L);

        orden.verify(productoRepository)
                .findByIdParaCompra(2L);
    }

    @Test
    void consolidarProductosRepetidos() {

        Producto producto = producto(
                1L, "Teclado", 50000, 10
        );

        prepararCliente();
        prepararProducto(producto);
        prepararPersistencia();

        BoletaResponse respuesta = boletaService.crear(
                compra(
                        detalle(1L, 2),
                        detalle(1L, 3)
                ),
                EMAIL
        );

        assertEquals(1, respuesta.detalles().size());
        assertEquals(5, respuesta.detalles().get(0).cantidad());
        assertEquals(250000L, respuesta.total());
        assertEquals(5, producto.getStock());

        verify(productoRepository, times(1))
                .findByIdParaCompra(1L);
    }

    @Test
    void rechazarCompraConStockInsuficiente() {

        Producto producto = producto(
                1L, "Monitor", 150000, 3
        );

        prepararCliente();
        prepararProducto(producto);

        assertThrows(
                ConflictoException.class,
                () -> boletaService.crear(
                        compra(detalle(1L, 4)),
                        EMAIL
                )
        );

        assertEquals(3, producto.getStock());

        verifyNoInteractions(boletaRepository);
    }

    @Test
    void rechazarProductosRepetidosQueSuperanStock() {

        Producto producto = producto(
                1L, "Teclado", 50000, 4
        );

        prepararCliente();
        prepararProducto(producto);

        assertThrows(
                ConflictoException.class,
                () -> boletaService.crear(
                        compra(
                                detalle(1L, 2),
                                detalle(1L, 3)
                        ),
                        EMAIL
                )
        );

        assertEquals(4, producto.getStock());

        verifyNoInteractions(boletaRepository);
    }

    @Test
    void rechazarProductoInexistenteSinDescontarStock() {

        Producto producto = producto(
                1L, "Monitor", 150000, 5
        );

        prepararCliente();
        prepararProducto(producto);

        when(productoRepository.findByIdParaCompra(99L))
                .thenReturn(Optional.empty());

        assertThrows(
                RecursoNoEncontradoException.class,
                () -> boletaService.crear(
                        compra(
                                detalle(1L, 2),
                                detalle(99L, 1)
                        ),
                        EMAIL
                )
        );

        assertEquals(5, producto.getStock());

        verifyNoInteractions(boletaRepository);
    }

    @Test
    void rechazarUsuarioInexistente() {

        when(usuarioRepository.findByEmail(EMAIL))
                .thenReturn(Optional.empty());

        assertThrows(
                RecursoNoEncontradoException.class,
                () -> boletaService.crear(
                        compra(detalle(1L, 1)),
                        EMAIL
                )
        );

        verifyNoInteractions(
                productoRepository,
                boletaRepository
        );
    }

    @Test
    void rechazarCompraVacia() {

        prepararCliente();

        assertThrows(
                ConflictoException.class,
                () -> boletaService.crear(
                        new BoletaRequest(List.of()),
                        EMAIL
                )
        );

        verifyNoInteractions(
                productoRepository,
                boletaRepository
        );
    }

    @Test
    void rechazarCantidadesInvalidas() {

        prepararCliente();

        Integer[] cantidades = {0, -1, null};

        for (Integer cantidad : cantidades) {

            assertThrows(
                    ConflictoException.class,
                    () -> boletaService.crear(
                            compra(detalle(1L, cantidad)),
                            EMAIL
                    )
            );
        }

        verifyNoInteractions(
                productoRepository,
                boletaRepository
        );
    }

    @Test
    void rechazarIdentificadoresInvalidos() {

        prepararCliente();

        Long[] identificadores = {0L, -1L, null};

        for (Long id : identificadores) {

            assertThrows(
                    ConflictoException.class,
                    () -> boletaService.crear(
                            compra(detalle(id, 1)),
                            EMAIL
                    )
            );
        }

        verifyNoInteractions(
                productoRepository,
                boletaRepository
        );
    }

    @Test
    void rechazarPrecioInvalido() {

        Producto producto = producto(
                1L, "Audifonos", 100000, 5
        );

        producto.setOferta(true);
        producto.setPrecioOferta(120000);

        prepararCliente();
        prepararProducto(producto);

        assertThrows(
                ConflictoException.class,
                () -> boletaService.crear(
                        compra(detalle(1L, 1)),
                        EMAIL
                )
        );

        assertEquals(5, producto.getStock());

        verifyNoInteractions(boletaRepository);
    }

    @Test
    void rechazarCompraConMasDeCienLineas() {

        prepararCliente();

        BoletaRequest solicitud = new BoletaRequest(
                Collections.nCopies(
                        101,
                        detalle(1L, 1)
                )
        );

        assertThrows(
                ConflictoException.class,
                () -> boletaService.crear(
                        solicitud,
                        EMAIL
                )
        );

        verifyNoInteractions(
                productoRepository,
                boletaRepository
        );
    }

    @Test
    void listarBoletasExistentes() {

        Producto producto = producto(
                1L, "Teclado", 50000, 10
        );

        Boleta primera = new Boleta(cliente);
        primera.agregarDetalle(producto, 2, 50000);

        Boleta segunda = new Boleta(cliente);
        segunda.agregarDetalle(producto, 1, 50000);

        ReflectionTestUtils.setField(
                primera, "id", 1L
        );

        ReflectionTestUtils.setField(
                segunda, "id", 2L
        );

        when(boletaRepository.findAllByOrderByFechaDescIdDesc())
                .thenReturn(List.of(segunda, primera));

        List<BoletaResponse> respuesta =
                boletaService.listar();

        assertEquals(2, respuesta.size());
        assertEquals(2L, respuesta.get(0).id());
        assertEquals(50000L, respuesta.get(0).total());
        assertEquals(1L, respuesta.get(1).id());
        assertEquals(100000L, respuesta.get(1).total());

        verify(boletaRepository)
                .findAllByOrderByFechaDescIdDesc();
    }

    @Test
    void consultarBoletaPorId() {

        Producto producto = producto(
                1L, "Monitor", 150000, 5
        );

        Boleta boleta = new Boleta(cliente);

        boleta.agregarDetalle(producto, 1, 150000);

        ReflectionTestUtils.setField(
                boleta, "id", 20L
        );

        when(boletaRepository.findById(20L))
                .thenReturn(Optional.of(boleta));

        BoletaResponse respuesta =
                boletaService.buscarPorId(20L);

        assertEquals(20L, respuesta.id());
        assertEquals(cliente.getId(), respuesta.usuarioId());
        assertEquals(150000L, respuesta.total());
        assertEquals(1, respuesta.detalles().size());
        assertEquals("Monitor", respuesta.detalles().get(0).nombreProducto());
    }

    @Test
    void rechazarConsultaDeBoletaInexistente() {

        when(boletaRepository.findById(999L))
                .thenReturn(Optional.empty());

        assertThrows(
                RecursoNoEncontradoException.class,
                () -> boletaService.buscarPorId(999L)
        );

        verify(boletaRepository).findById(999L);
    }
}
