package cl.duoc.techstore.techstore_backend.api;

import cl.duoc.techstore.techstore_backend.model.Rol;
import cl.duoc.techstore.techstore_backend.model.Usuario;
import cl.duoc.techstore.techstore_backend.repository.UsuarioRepository;
import cl.duoc.techstore.techstore_backend.service.JwtService;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest(properties =
        "spring.datasource.url=jdbc:h2:mem:techstore_usuarios_test")
@AutoConfigureMockMvc
@Transactional
class ApiUsuariosTest {

    private static final String URL = "/api/v1/usuarios";
    private static final String CLAVE = "ClaveTest123";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private UsuarioRepository repository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private JwtService jwtService;

    private Usuario admin;
    private Usuario vendedor;
    private Usuario cliente;

    private String tokenAdmin;
    private String tokenVendedor;
    private String tokenCliente;

    @BeforeEach
    void configurar() {

        admin = crearUsuario(
                "admin-test@example.test",
                Rol.ADMIN
        );

        vendedor = crearUsuario(
                "vendedor-test@example.test",
                Rol.VENDEDOR
        );

        cliente = crearUsuario(
                "cliente-test@example.test",
                Rol.CLIENTE
        );

        repository.flush();

        tokenAdmin = "Bearer " + jwtService.generarToken(admin);

        tokenVendedor = "Bearer " +
                jwtService.generarToken(vendedor);

        tokenCliente = "Bearer " +
                jwtService.generarToken(cliente);
    }

    private Usuario crearUsuario(String email, Rol rol) {

        return repository.save(new Usuario(
                null,
                "Usuario Test",
                email,
                passwordEncoder.encode(CLAVE),
                rol
        ));
    }

    private String cuerpo(
            String email,
            String password,
            String rol) {

        String claveJson = password == null
                ? "null"
                : "\"" + password + "\"";

        return """
                {
                    "nombre": "Usuario Prueba",
                    "email": "%s",
                    "password": %s,
                    "rol": "%s",
                    "run": "12345678-5",
                    "apellidos": "Apellido Prueba",
                    "region": "Metropolitana",
                    "comuna": "Santiago",
                    "direccion": "Direccion Prueba"
                }
                """.formatted(email, claveJson, rol);
    }

    @Test
    void adminPuedeListarUsuariosSinPassword() throws Exception {

        mockMvc.perform(get(URL)
                        .header("Authorization", tokenAdmin))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isArray())
                .andExpect(jsonPath("$[0].id").exists())
                .andExpect(
                        jsonPath("$[*].password")
                                .doesNotHaveJsonPath()
                );
    }

    @Test
    void adminPuedeConsultarUsuarioPorId() throws Exception {

        mockMvc.perform(get(URL + "/" + vendedor.getId())
                        .header("Authorization", tokenAdmin))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.email")
                        .value(vendedor.getEmail()))
                .andExpect(jsonPath("$.rol").value("VENDEDOR"))
                .andExpect(jsonPath("$.password")
                        .doesNotHaveJsonPath());
    }

    @Test
    void adminPuedeCrearVendedorConBCrypt() throws Exception {

        String email = "nuevo-vendedor@example.test";

        mockMvc.perform(post(URL)
                        .header("Authorization", tokenAdmin)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(cuerpo(email, CLAVE, "VENDEDOR")))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").exists())
                .andExpect(jsonPath("$.email").value(email))
                .andExpect(jsonPath("$.rol").value("VENDEDOR"))
                .andExpect(jsonPath("$.comuna").value("Santiago"))
                .andExpect(jsonPath("$.password")
                        .doesNotHaveJsonPath());

        Usuario guardado = repository.findByEmail(email)
                .orElseThrow();

        assertNotEquals(CLAVE, guardado.getPassword());

        assertTrue(
                passwordEncoder.matches(
                        CLAVE,
                        guardado.getPassword()
                )
        );

        mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                    "email": "%s",
                                    "password": "%s"
                                }
                                """.formatted(email, CLAVE)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.token").exists())
                .andExpect(jsonPath("$.rol").value("VENDEDOR"));
    }

    @Test
    void rechazarCreacionConEmailDuplicado() throws Exception {

        mockMvc.perform(post(URL)
                        .header("Authorization", tokenAdmin)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(cuerpo(
                                vendedor.getEmail(),
                                CLAVE,
                                "VENDEDOR"
                        )))
                .andExpect(status().isConflict());
    }

    @Test
    void rechazarCreacionConDatosInvalidos() throws Exception {

        String email = "invalido@example.test";

        List<String> solicitudes = List.of(
                cuerpo(email, null, "VENDEDOR"),
                cuerpo(email, "123", "VENDEDOR"),
                cuerpo(email, " ".repeat(6), "VENDEDOR"),
                cuerpo(email, "x".repeat(73), "VENDEDOR"),
                cuerpo("correo-invalido", CLAVE, "VENDEDOR"),
                cuerpo(email, CLAVE, "ROL_INEXISTENTE"),
                "{}"
        );

        for (String solicitud : solicitudes) {

            mockMvc.perform(post(URL)
                            .header("Authorization", tokenAdmin)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(solicitud))
                    .andExpect(status().isBadRequest());
        }

        assertFalse(repository.existsByEmail(email));
    }

    @Test
    void adminPuedeActualizarYEliminarUsuario() throws Exception {

        Long id = vendedor.getId();

        String hashAnterior = vendedor.getPassword();

        mockMvc.perform(put(URL + "/" + id)
                        .header("Authorization", tokenAdmin)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(cuerpo(
                                vendedor.getEmail(),
                                null,
                                "CLIENTE"
                        )))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.rol").value("CLIENTE"))
                .andExpect(jsonPath("$.password")
                        .doesNotHaveJsonPath());

        Usuario actualizado = repository.findById(id)
                .orElseThrow();

        assertEquals(hashAnterior, actualizado.getPassword());
        assertEquals(Rol.CLIENTE, actualizado.getRol());

        String nuevaClave = "NuevaClave123";

        mockMvc.perform(put(URL + "/" + id)
                        .header("Authorization", tokenAdmin)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(cuerpo(
                                vendedor.getEmail(),
                                nuevaClave,
                                "VENDEDOR"
                        )))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.rol").value("VENDEDOR"))
                .andExpect(jsonPath("$.password")
                        .doesNotHaveJsonPath());

        Usuario conNuevaClave = repository.findById(id)
                .orElseThrow();

        assertTrue(passwordEncoder.matches(
                nuevaClave,
                conNuevaClave.getPassword()
        ));

        assertFalse(passwordEncoder.matches(
                CLAVE,
                conNuevaClave.getPassword()
        ));

        mockMvc.perform(delete(URL + "/" + id)
                        .header("Authorization", tokenAdmin))
                .andExpect(status().isNoContent());

        repository.flush();

        assertFalse(repository.existsById(id));
    }

    @Test
    void rechazarActualizacionConEmailDuplicado() throws Exception {

        mockMvc.perform(put(URL + "/" + vendedor.getId())
                        .header("Authorization", tokenAdmin)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(cuerpo(
                                cliente.getEmail(),
                                null,
                                "VENDEDOR"
                        )))
                .andExpect(status().isConflict());
    }

    @Test
    void devolver404ParaUsuarioInexistente() throws Exception {

        String ruta = URL + "/" + Long.MAX_VALUE;

        mockMvc.perform(get(ruta)
                        .header("Authorization", tokenAdmin))
                .andExpect(status().isNotFound());

        mockMvc.perform(put(ruta)
                        .header("Authorization", tokenAdmin)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(cuerpo(
                                "inexistente@example.test",
                                null,
                                "CLIENTE"
                        )))
                .andExpect(status().isNotFound());

        mockMvc.perform(delete(ruta)
                        .header("Authorization", tokenAdmin))
                .andExpect(status().isNotFound());
    }

    @Test
    void impedirQueAdminElimineOQuiteSuPropioRol()
            throws Exception {

        mockMvc.perform(delete(URL + "/" + admin.getId())
                        .header("Authorization", tokenAdmin))
                .andExpect(status().isConflict());

        mockMvc.perform(put(URL + "/" + admin.getId())
                        .header("Authorization", tokenAdmin)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(cuerpo(
                                admin.getEmail(),
                                null,
                                "CLIENTE"
                        )))
                .andExpect(status().isConflict());

        assertTrue(repository.existsById(admin.getId()));
        assertEquals(Rol.ADMIN, admin.getRol());
    }

    private void comprobarAcceso(
            String token,
            int estadoEsperado) throws Exception {

        String ruta = URL + "/" + vendedor.getId();

        List<MockHttpServletRequestBuilder> solicitudes = List.of(
                get(URL),
                get(ruta),
                post(URL)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(cuerpo(
                                "nuevo@example.test",
                                CLAVE,
                                "CLIENTE"
                        )),
                put(ruta)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(cuerpo(
                                vendedor.getEmail(),
                                null,
                                "VENDEDOR"
                        )),
                delete(ruta)
        );

        for (MockHttpServletRequestBuilder solicitud : solicitudes) {

            if (token != null) {
                solicitud.header("Authorization", token);
            }

            mockMvc.perform(solicitud)
                    .andExpect(status().is(estadoEsperado));
        }
    }

    @Test
    void rechazarSolicitudesSinTokenOConTokenInvalido()
            throws Exception {

        comprobarAcceso(null, 401);

        comprobarAcceso("Bearer token-invalido", 401);
    }

    @Test
    void vendedorNoPuedeAdministrarUsuarios() throws Exception {

        comprobarAcceso(tokenVendedor, 403);
    }

    @Test
    void clienteNoPuedeAdministrarUsuarios() throws Exception {

        comprobarAcceso(tokenCliente, 403);
    }
}
