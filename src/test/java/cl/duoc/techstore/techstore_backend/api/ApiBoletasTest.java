package cl.duoc.techstore.techstore_backend.api;

import cl.duoc.techstore.techstore_backend.model.Categoria;
import cl.duoc.techstore.techstore_backend.model.Producto;
import cl.duoc.techstore.techstore_backend.model.Rol;
import cl.duoc.techstore.techstore_backend.model.Usuario;

import cl.duoc.techstore.techstore_backend.repository.BoletaRepository;
import cl.duoc.techstore.techstore_backend.repository.DetalleBoletaRepository;
import cl.duoc.techstore.techstore_backend.repository.ProductoRepository;
import cl.duoc.techstore.techstore_backend.repository.UsuarioRepository;
import cl.duoc.techstore.techstore_backend.repository.CategoriaRepository;

import cl.duoc.techstore.techstore_backend.service.JwtService;

import com.jayway.jsonpath.JsonPath;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;

import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;

import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

import java.util.UUID;
import java.util.concurrent.Callable;
import java.util.concurrent.CyclicBarrier;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import cl.duoc.techstore.techstore_backend.dto.BoletaRequest;
import cl.duoc.techstore.techstore_backend.dto.BoletaResponse;
import cl.duoc.techstore.techstore_backend.exception.ConflictoException;
import cl.duoc.techstore.techstore_backend.service.BoletaService;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import static org.junit.jupiter.api.Assertions.assertThrows;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:techstore_boletas_test",
        "spring.jpa.open-in-view=false"
})
@AutoConfigureMockMvc
class ApiBoletasTest {

    private static final String API = "/api/v1/boletas";

    @Autowired
    private MockMvc mvc;

    @Autowired
    private JwtService jwtService;

    @Autowired
    private UsuarioRepository usuarioRepository;

    @Autowired
    private ProductoRepository productoRepository;

    @Autowired
    private CategoriaRepository categoriaRepository;

    @Autowired
    private BoletaRepository boletaRepository;

    @Autowired
    private DetalleBoletaRepository detalleBoletaRepository;

    private Usuario cliente;
    private Producto productoNormal;
    private Producto productoOferta;

    @BeforeEach
    void prepararDatos() {

        cliente = usuarioRepository.saveAndFlush(
                new Usuario(
                        null,
                        "Cliente Boletas Test",
                        "boletas-" + UUID.randomUUID() + "@example.test",
                        "sin-uso-en-pruebas",
                        Rol.CLIENTE
                )
        );

        Categoria categoria = categoriaRepository
                .findFirstByNombre("Accesorios")
                .orElseThrow();

        productoNormal = crearProducto(
                categoria,
                "Producto Normal Test",
                100000,
                5,
                false,
                0
        );

        productoOferta = crearProducto(
                categoria,
                "Producto Oferta Test",
                79990,
                1,
                true,
                59990
        );
    }

    @AfterEach
    void limpiarDatos() {

        // Base H2 exclusiva de esta clase.
        // Se eliminan primero los registros dependientes.

        detalleBoletaRepository.deleteAllInBatch();
        boletaRepository.deleteAllInBatch();

        if (productoNormal != null) {
            productoRepository.deleteById(
                    productoNormal.getId()
            );
        }

        if (productoOferta != null) {
            productoRepository.deleteById(
                    productoOferta.getId()
            );
        }

        if (cliente != null) {
            usuarioRepository.deleteById(
                    cliente.getId()
            );
        }
    }

    private Producto crearProducto(
            Categoria categoria,
            String nombre,
            int precio,
            int stock,
            boolean oferta,
            int precioOferta) {

        Producto producto = new Producto();

        producto.setCodigo("TEST-" + UUID.randomUUID());
        producto.setNombre(nombre);
        producto.setPrecio(precio);
        producto.setStock(stock);
        producto.setStockCritico(0);
        producto.setCategoria(categoria);
        producto.setOferta(oferta);
        producto.setPrecioOferta(precioOferta);

        return productoRepository.saveAndFlush(producto);
    }

    private String bearer(String email) {

        Usuario usuario = usuarioRepository
                .findByEmail(email)
                .orElseThrow();

        return "Bearer " + jwtService.generarToken(usuario);
    }

    private String admin() {
        return bearer("admin@techstore.cl");
    }

    private String vendedor() {
        return bearer("vendedor@techstore.cl");
    }

    private String clienteToken() {
        return bearer(cliente.getEmail());
    }

    private String compraJson(Long productoId, int cantidad) {

        return """
                {
                  "detalles": [
                    {
                      "productoId": %d,
                      "cantidad": %d
                    }
                  ]
                }
                """.formatted(productoId, cantidad);
    }

    private ResultActions comprar(
            String token,
            String json) throws Exception {

        return mvc.perform(
                post(API)
                        .header(HttpHeaders.AUTHORIZATION, token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json)
        );
    }

    private int stock(Long productoId) {

        return productoRepository
                .findById(productoId)
                .orElseThrow()
                .getStock();
    }

    private long crearBoletaValida() throws Exception {

        String respuesta = comprar(
                admin(),
                compraJson(productoNormal.getId(), 1)
        )
                .andExpect(status().isCreated())
                .andReturn()
                .getResponse()
                .getContentAsString();

        Number id = JsonPath.read(respuesta, "$.id");

        return id.longValue();
    }

    // ---------- Compras exitosas ----------

    @Test
    void clienteRegistraCompraYDescuentaStock() throws Exception {

        String json = """
                {
                  "detalles": [
                    {"productoId": %d, "cantidad": 1},
                    {"productoId": %d, "cantidad": 1},
                    {"productoId": %d, "cantidad": 1}
                  ]
                }
                """.formatted(
                productoNormal.getId(),
                productoNormal.getId(),
                productoOferta.getId()
        );

        comprar(clienteToken(), json)
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").isNumber())
                .andExpect(jsonPath("$.usuarioId")
                        .value(cliente.getId().intValue()))
                .andExpect(jsonPath("$.usuarioEmail")
                        .value(cliente.getEmail()))
                .andExpect(jsonPath("$.total").value(259990))
                .andExpect(jsonPath("$.detalles.length()").value(2))
                .andExpect(jsonPath("$.detalles[0].id").isNumber())
                .andExpect(jsonPath("$.detalles[0].cantidad").value(2))
                .andExpect(jsonPath("$.detalles[1].precioUnitario").value(59990))
                .andExpect(jsonPath("$.password").doesNotExist());

        assertThat(stock(productoNormal.getId()))
                .isEqualTo(3);

        assertThat(stock(productoOferta.getId()))
                .isZero();

        assertThat(boletaRepository.count())
                .isEqualTo(1);

        assertThat(detalleBoletaRepository.count())
                .isEqualTo(2);
    }

    @Test
    void adminRegistraCompra() throws Exception {

        comprar(
                admin(),
                compraJson(productoNormal.getId(), 1)
        )
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.usuarioEmail")
                        .value("admin@techstore.cl"))
                .andExpect(jsonPath("$.total").value(100000));

        assertThat(stock(productoNormal.getId()))
                .isEqualTo(4);
    }

    // ---------- Consultas autorizadas ----------

    @Test
    void adminListaBoletas() throws Exception {

        long id = crearBoletaValida();

        mvc.perform(get(API)
                        .header(HttpHeaders.AUTHORIZATION, admin()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].id").value((int) id))
                .andExpect(jsonPath("$[0].total").value(100000))
                .andExpect(jsonPath("$[0].password").doesNotExist());
    }

    @Test
    void vendedorConsultaBoleta() throws Exception {

        long id = crearBoletaValida();

        mvc.perform(get(API + "/" + id)
                        .header(HttpHeaders.AUTHORIZATION, vendedor()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value((int) id))
                .andExpect(jsonPath("$.detalles.length()").value(1))
                .andExpect(jsonPath("$.total").value(100000));
    }

    @Test
    void vendedorListaBoletas() throws Exception {

        crearBoletaValida();

        mvc.perform(get(API)
                        .header(HttpHeaders.AUTHORIZATION, vendedor()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1));
    }

    // ---------- Restricciones de seguridad ----------

    @Test
    void clienteNoPuedeListarBoletas() throws Exception {

        mvc.perform(get(API)
                        .header(HttpHeaders.AUTHORIZATION, clienteToken()))
                .andExpect(status().isForbidden());
    }

    @Test
    void clienteNoPuedeConsultarBoleta() throws Exception {

        long id = crearBoletaValida();

        mvc.perform(get(API + "/" + id)
                        .header(HttpHeaders.AUTHORIZATION, clienteToken()))
                .andExpect(status().isForbidden());
    }

    @Test
    void vendedorNoPuedeRegistrarCompra() throws Exception {

        comprar(
                vendedor(),
                compraJson(productoNormal.getId(), 1)
        )
                .andExpect(status().isForbidden());

        assertThat(boletaRepository.count()).isZero();

        assertThat(stock(productoNormal.getId()))
                .isEqualTo(5);
    }

    @Test
    void accesoSinTokenEsRechazado() throws Exception {

        mvc.perform(get(API))
                .andExpect(status().isUnauthorized());

        mvc.perform(post(API)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(compraJson(productoNormal.getId(), 1)))
                .andExpect(status().isUnauthorized());

        mvc.perform(get(API + "/1"))
                .andExpect(status().isUnauthorized());

        mvc.perform(get(API)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer falso"))
                .andExpect(status().isUnauthorized());
    }

    // ---------- Validacion de solicitudes ----------

    @Test
    void rechazaCantidadInvalida() throws Exception {

        comprar(
                clienteToken(),
                compraJson(productoNormal.getId(), 0)
        )
                .andExpect(status().isBadRequest());

        comprar(
                clienteToken(),
                compraJson(productoNormal.getId(), -1)
        )
                .andExpect(status().isBadRequest());

        assertThat(boletaRepository.count()).isZero();
    }

    @Test
    void rechazaCompraSinProductos() throws Exception {

        comprar(clienteToken(), """
                {"detalles":[]}
                """)
                .andExpect(status().isBadRequest());

        assertThat(boletaRepository.count()).isZero();
    }

    @Test
    void rechazaProductoInexistente() throws Exception {

        comprar(
                clienteToken(),
                compraJson(Long.MAX_VALUE, 1)
        )
                .andExpect(status().isNotFound());

        assertThat(boletaRepository.count()).isZero();
    }

    @Test
    void consultaBoletaInexistente() throws Exception {

        mvc.perform(get(API + "/" + Long.MAX_VALUE)
                        .header(HttpHeaders.AUTHORIZATION, admin()))
                .andExpect(status().isNotFound());
    }

    // ---------- Stock e integridad ----------

    @Test
    void rechazaStockInsuficiente() throws Exception {

        comprar(
                clienteToken(),
                compraJson(productoNormal.getId(), 6)
        )
                .andExpect(status().isConflict());

        assertThat(stock(productoNormal.getId()))
                .isEqualTo(5);

        assertThat(boletaRepository.count())
                .isZero();

        assertThat(detalleBoletaRepository.count())
                .isZero();
    }

    @Test
    void compraRechazadaNoDejaCambiosParciales() throws Exception {

        String json = """
                {
                  "detalles": [
                    {"productoId": %d, "cantidad": 2},
                    {"productoId": %d, "cantidad": 2}
                  ]
                }
                """.formatted(
                productoNormal.getId(),
                productoOferta.getId()
        );

        comprar(clienteToken(), json)
                .andExpect(status().isConflict());

        assertThat(stock(productoNormal.getId()))
                .isEqualTo(5);

        assertThat(stock(productoOferta.getId()))
                .isEqualTo(1);

        assertThat(boletaRepository.count())
                .isZero();

        assertThat(detalleBoletaRepository.count())
                .isZero();
    }

    @Test
    void adminNoPuedeModificarNiEliminarBoletas() throws Exception {

        long id = crearBoletaValida();

        mvc.perform(delete(API + "/" + id)
                        .header(HttpHeaders.AUTHORIZATION, admin()))
                .andExpect(status().isForbidden());

        mvc.perform(put(API + "/" + id)
                        .header(HttpHeaders.AUTHORIZATION, admin())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(compraJson(productoNormal.getId(), 1)))
                .andExpect(status().isForbidden());

        assertThat(boletaRepository.existsById(id))
                .isTrue();

        assertThat(stock(productoNormal.getId()))
                .isEqualTo(4);
    }


    // ---------- Integridad transaccional y concurrencia ----------

    @Autowired
    private BoletaService boletaService;

    @Autowired
    private PlatformTransactionManager transactionManager;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    private BoletaRequest solicitudCompra(
            Long productoId,
            int cantidad) {

        return new BoletaRequest(
                java.util.List.of(
                        new BoletaRequest.DetalleRequest(
                                productoId,
                                cantidad
                        )
                )
        );
    }

    @Test
    void revierteCompraAnteErrorPosterior() {

        Long productoId = productoNormal.getId();

        assertThat(stock(productoId))
                .isEqualTo(5);

        assertThat(boletaRepository.count())
                .isZero();

        assertThat(detalleBoletaRepository.count())
                .isZero();

        TransactionTemplate transaccion =
                new TransactionTemplate(transactionManager);

        IllegalStateException error = assertThrows(
                IllegalStateException.class,
                () -> transaccion.executeWithoutResult(estado -> {

                    BoletaResponse respuesta =
                            boletaService.crear(
                                    solicitudCompra(productoId, 2),
                                    cliente.getEmail()
                            );

                    assertThat(respuesta.id())
                            .isNotNull();

                    assertThat(respuesta.total())
                            .isEqualTo(200000L);

                    // Comprobar las escrituras mediante SQL
                    // dentro de la misma transaccion.

                    assertThat(jdbcTemplate.queryForObject(
                            "SELECT stock FROM producto WHERE id = ?",
                            Integer.class,
                            productoId
                    )).isEqualTo(3);

                    assertThat(jdbcTemplate.queryForObject(
                            "SELECT COUNT(*) FROM boleta",
                            Long.class
                    )).isEqualTo(1L);

                    assertThat(jdbcTemplate.queryForObject(
                            "SELECT COUNT(*) FROM detalle_boleta",
                            Long.class
                    )).isEqualTo(1L);

                    // Provocar un error despues de las escrituras.

                    throw new IllegalStateException(
                            "Error controlado para verificar rollback"
                    );
                })
        );

        assertThat(error.getMessage())
                .isEqualTo(
                        "Error controlado para verificar rollback"
                );

        // Comprobar los datos fuera de la transaccion revertida.

        assertThat(stock(productoId))
                .isEqualTo(5);

        assertThat(boletaRepository.count())
                .isZero();

        assertThat(detalleBoletaRepository.count())
                .isZero();
    }

    @Test
    void comprasConcurrentesNoSuperanStock() throws Exception {

        Long productoId = productoOferta.getId();

        String emailComprador = cliente.getEmail();

        assertThat(stock(productoId))
                .isEqualTo(1);

        assertThat(boletaRepository.count())
                .isZero();

        ExecutorService ejecutor =
                Executors.newFixedThreadPool(2);

        CyclicBarrier inicio =
                new CyclicBarrier(2);

        Callable<Boolean> comprarUnidad = () -> {

            // Ambas tareas esperan antes de iniciar la compra.

            inicio.await(10, TimeUnit.SECONDS);

            try {

                BoletaResponse respuesta =
                        boletaService.crear(
                                solicitudCompra(productoId, 1),
                                emailComprador
                        );

                assertThat(respuesta.id())
                        .isNotNull();

                assertThat(respuesta.total())
                        .isEqualTo(59990L);

                return true;

            } catch (ConflictoException excepcion) {

                assertThat(excepcion.getMessage())
                        .contains("Stock insuficiente");

                return false;
            }
        };

        try {

            Future<Boolean> compraA =
                    ejecutor.submit(comprarUnidad);

            Future<Boolean> compraB =
                    ejecutor.submit(comprarUnidad);

            boolean resultadoA =
                    compraA.get(20, TimeUnit.SECONDS);

            boolean resultadoB =
                    compraB.get(20, TimeUnit.SECONDS);

            // Exactamente una compra debe ser aceptada.

            assertThat(
                    java.util.List.of(resultadoA, resultadoB)
            ).containsExactlyInAnyOrder(true, false);

            assertThat(stock(productoId))
                    .isZero();

            assertThat(boletaRepository.count())
                    .isEqualTo(1);

            assertThat(detalleBoletaRepository.count())
                    .isEqualTo(1);

            assertThat(boletaRepository.findAll().get(0).getTotal())
                    .isEqualTo(59990L);

        } finally {

            ejecutor.shutdownNow();

            assertThat(
                    ejecutor.awaitTermination(
                            15,
                            TimeUnit.SECONDS
                    )
            ).isTrue();
        }
    }
}
