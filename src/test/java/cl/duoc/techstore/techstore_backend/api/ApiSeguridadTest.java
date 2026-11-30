package cl.duoc.techstore.techstore_backend.api;

import cl.duoc.techstore.techstore_backend.model.Rol;
import cl.duoc.techstore.techstore_backend.model.Usuario;
import cl.duoc.techstore.techstore_backend.repository.CategoriaRepository;
import cl.duoc.techstore.techstore_backend.repository.ProductoRepository;
import cl.duoc.techstore.techstore_backend.repository.UsuarioRepository;
import cl.duoc.techstore.techstore_backend.service.JwtService;
import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.options;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/*
 * Pruebas de integración: levantan la aplicación completa con la base H2 en memoria
 * y revisan autenticación, permisos por rol y productos. Cada prueba se revierte.
 */
@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class ApiSeguridadTest {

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

    // Los usuarios ADMIN y VENDEDOR los crea DataInitializer al iniciar.
    private String bearer(String email) {
        Usuario usuario = usuarioRepository.findByEmail(email).orElseThrow();
        return "Bearer " + jwtService.generarToken(usuario);
    }

    private String admin() {
        return bearer("admin@techstore.cl");
    }

    private String vendedor() {
        return bearer("vendedor@techstore.cl");
    }

    private String cliente() {
        usuarioRepository.save(
                new Usuario(null, "Cliente", "cliente@correo.cl", "sin-uso", Rol.CLIENTE));
        return bearer("cliente@correo.cl");
    }

    private Long idDeProducto(String codigo) {
        return productoRepository.findByCodigo(codigo).orElseThrow().getId();
    }

    private String productoJson(String codigo, int precio, boolean oferta, int precioOferta,
                                Long categoriaId) {
        return """
                {"codigo":"%s","nombre":"Mouse","precio":%d,"stock":10,"stockCritico":2,
                 "oferta":%b,"precioOferta":%d,"categoria":{"id":%d}}
                """.formatted(codigo, precio, oferta, precioOferta, categoriaId);
    }

    private String productoValido(String codigo) {
        Long categoriaId = categoriaRepository.findFirstByNombre("Accesorios").orElseThrow().getId();
        return productoJson(codigo, 29990, false, 0, categoriaId);
    }

    // ---------- Autenticación ----------

    @Test
    void registroCreaUnClienteYDevuelveSuToken() throws Exception {
        mvc.perform(post("/api/v1/auth/registro")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"nombre":"Ana","email":"ana@correo.cl","password":"123456"}
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.rol").value("CLIENTE"))
                .andExpect(jsonPath("$.token").isNotEmpty())
                .andExpect(jsonPath("$.password").doesNotExist());
    }

    @Test
    void registroRechazaUnEmailRepetido() throws Exception {
        mvc.perform(post("/api/v1/auth/registro")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"nombre":"Otro","email":"admin@techstore.cl","password":"123456"}
                                """))
                .andExpect(status().isConflict());
    }

    @Test
    void registroInformaLosCamposInvalidos() throws Exception {
        mvc.perform(post("/api/v1/auth/registro")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"nombre":"","email":"no-es-un-email","password":"123"}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detalles.nombre").exists())
                .andExpect(jsonPath("$.detalles.email").exists())
                .andExpect(jsonPath("$.detalles.password").exists());
    }

    @Test
    void elTokenDelLoginPermiteEntrarAUnaRutaProtegida() throws Exception {
        mvc.perform(post("/api/v1/auth/registro")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"nombre":"Ana","email":"ana@correo.cl","password":"123456"}
                                """))
                .andExpect(status().isCreated());

        String respuesta = mvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"email":"ana@correo.cl","password":"123456"}
                                """))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        String token = JsonPath.read(respuesta, "$.token");

        mvc.perform(get("/api/v1/auth/yo").header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.email").value("ana@correo.cl"))
                .andExpect(jsonPath("$.roles[0]").value("ROLE_CLIENTE"));
    }

    @Test
    void loginRechazaCredencialesIncorrectas() throws Exception {
        mvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"email":"admin@techstore.cl","password":"incorrecta"}
                                """))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void sinTokenOConTokenFalsoRespondeNoAutenticado() throws Exception {
        mvc.perform(get("/api/v1/auth/yo"))
                .andExpect(status().isUnauthorized());
        mvc.perform(get("/api/v1/auth/yo").header(HttpHeaders.AUTHORIZATION, "Bearer falso"))
                .andExpect(status().isUnauthorized());
        mvc.perform(post("/api/v1/auth/refresh"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void refreshEntregaUnTokenValidoAQuienTieneSesion() throws Exception {
        String respuesta = mvc.perform(post("/api/v1/auth/refresh")
                        .header(HttpHeaders.AUTHORIZATION, vendedor()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.rol").value("VENDEDOR"))
                .andReturn().getResponse().getContentAsString();
        String token = JsonPath.read(respuesta, "$.token");

        assertThat(jwtService.esValido(token)).isTrue();
    }

    // ---------- Permisos por rol ----------

    @Test
    void elCatalogoEsPublico() throws Exception {
        mvc.perform(get("/api/v1/productos"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(6));
        mvc.perform(get("/api/v1/categorias"))
                .andExpect(status().isOk());
        mvc.perform(get("/api/v1/productos/" + idDeProducto("TEC001")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.categoria.nombre").value("Computación"));
    }

    @Test
    void sinTokenNoSePuedeCrearUnProducto() throws Exception {
        mvc.perform(post("/api/v1/productos")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(productoValido("TEC007")))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void elClienteNoPuedeCrearProductos() throws Exception {
        mvc.perform(post("/api/v1/productos")
                        .header(HttpHeaders.AUTHORIZATION, cliente())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(productoValido("TEC007")))
                .andExpect(status().isForbidden());
    }

    @Test
    void elVendedorNoPuedeModificarElCatalogo() throws Exception {
        Long id = idDeProducto("TEC001");
        String token = vendedor();

        mvc.perform(post("/api/v1/productos")
                        .header(HttpHeaders.AUTHORIZATION, token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(productoValido("TEC007")))
                .andExpect(status().isForbidden());
        mvc.perform(put("/api/v1/productos/" + id)
                        .header(HttpHeaders.AUTHORIZATION, token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(productoValido("TEC001")))
                .andExpect(status().isForbidden());
        mvc.perform(delete("/api/v1/productos/" + id).header(HttpHeaders.AUTHORIZATION, token))
                .andExpect(status().isForbidden());
        mvc.perform(post("/api/v1/categorias")
                        .header(HttpHeaders.AUTHORIZATION, token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"nombre":"Audio"}
                                """))
                .andExpect(status().isForbidden());

        assertThat(productoRepository.count()).isEqualTo(6);
    }

    // ---------- Productos como ADMIN ----------

    @Test
    void elAdministradorCreaActualizaYEliminaUnProducto() throws Exception {
        String token = admin();

        mvc.perform(post("/api/v1/productos")
                        .header(HttpHeaders.AUTHORIZATION, token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(productoValido("TEC007")))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.categoria.nombre").value("Accesorios"));
        Long id = idDeProducto("TEC007");

        mvc.perform(put("/api/v1/productos/" + id)
                        .header(HttpHeaders.AUTHORIZATION, token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(productoValido("TEC007").replace("29990", "19990")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.precio").value(19990));

        mvc.perform(delete("/api/v1/productos/" + id).header(HttpHeaders.AUTHORIZATION, token))
                .andExpect(status().isNoContent());
        mvc.perform(get("/api/v1/productos/" + id))
                .andExpect(status().isNotFound());
    }

    @Test
    void noAceptaUnCodigoRepetido() throws Exception {
        mvc.perform(post("/api/v1/productos")
                        .header(HttpHeaders.AUTHORIZATION, admin())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(productoValido("TEC001")))
                .andExpect(status().isConflict());
    }

    @Test
    void noAceptaUnPrecioDeOfertaMayorAlPrecio() throws Exception {
        Long categoriaId = categoriaRepository.findFirstByNombre("Accesorios").orElseThrow().getId();

        mvc.perform(post("/api/v1/productos")
                        .header(HttpHeaders.AUTHORIZATION, admin())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(productoJson("TEC007", 10000, true, 20000, categoriaId)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detalles.precioOfertaValido").exists());
    }

    @Test
    void noAceptaUnaCategoriaInexistente() throws Exception {
        mvc.perform(post("/api/v1/productos")
                        .header(HttpHeaders.AUTHORIZATION, admin())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(productoJson("TEC007", 10000, false, 0, 9999L)))
                .andExpect(status().isNotFound());
    }

    // ---------- CORS ----------

    @Test
    void permiteLasPeticionesDelFrontend() throws Exception {
        mvc.perform(options("/api/v1/productos")
                        .header(HttpHeaders.ORIGIN, "http://localhost:5173")
                        .header(HttpHeaders.ACCESS_CONTROL_REQUEST_METHOD, "POST"))
                .andExpect(status().isOk())
                .andExpect(header().string(HttpHeaders.ACCESS_CONTROL_ALLOW_ORIGIN,
                        "http://localhost:5173"));
    }

    @Test
    void rechazaLasPeticionesDeOtroOrigen() throws Exception {
        mvc.perform(options("/api/v1/productos")
                        .header(HttpHeaders.ORIGIN, "http://otro-sitio.test")
                        .header(HttpHeaders.ACCESS_CONTROL_REQUEST_METHOD, "POST"))
                .andExpect(status().isForbidden());
    }
}
