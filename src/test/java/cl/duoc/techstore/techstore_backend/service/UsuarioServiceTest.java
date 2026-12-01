package cl.duoc.techstore.techstore_backend.service;

import cl.duoc.techstore.techstore_backend.dto.UsuarioRequest;
import cl.duoc.techstore.techstore_backend.dto.UsuarioResponse;
import cl.duoc.techstore.techstore_backend.exception.ConflictoException;
import cl.duoc.techstore.techstore_backend.exception.RecursoNoEncontradoException;
import cl.duoc.techstore.techstore_backend.model.Rol;
import cl.duoc.techstore.techstore_backend.model.Usuario;
import cl.duoc.techstore.techstore_backend.repository.UsuarioRepository;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class UsuarioServiceTest {

    private UsuarioRepository repository;
    private PasswordEncoder passwordEncoder;
    private UsuarioService service;

    private static final String ADMIN = "admin@techstore.cl";
    private static final String EMAIL = "prueba@techstore.cl";

    @BeforeEach
    void configurar() {
        repository = mock(UsuarioRepository.class);
        passwordEncoder = mock(PasswordEncoder.class);

        service = new UsuarioService(repository, passwordEncoder);
    }

    private Usuario usuario() {
        return new Usuario(
                2L,
                "Usuario Prueba",
                EMAIL,
                "hash-existente",
                Rol.VENDEDOR
        );
    }

    private UsuarioRequest datos(
            String email,
            String password,
            Rol rol) {

        return new UsuarioRequest(
                "Usuario Prueba",
                email,
                password,
                rol,
                "12345678-5",
                "Apellido Prueba",
                "Metropolitana",
                "Santiago",
                "Direccion Prueba"
        );
    }

    @Test
    void listarUsuariosCorrectamente() {

        when(repository.findAll())
                .thenReturn(List.of(usuario()));

        List<UsuarioResponse> resultado = service.listar();

        assertEquals(1, resultado.size());
        assertEquals(EMAIL, resultado.get(0).email());
        assertEquals(Rol.VENDEDOR, resultado.get(0).rol());

        verify(repository).findAll();
    }

    @Test
    void buscarUsuarioExistente() {

        when(repository.findById(2L))
                .thenReturn(Optional.of(usuario()));

        UsuarioResponse resultado = service.buscarPorId(2L);

        assertEquals(Long.valueOf(2), resultado.id());
        assertEquals(EMAIL, resultado.email());

        verify(repository).findById(2L);
    }

    @Test
    void buscarUsuarioInexistente() {

        when(repository.findById(999L))
                .thenReturn(Optional.empty());

        assertThrows(
                RecursoNoEncontradoException.class,
                () -> service.buscarPorId(999L)
        );
    }

    @Test
    void crearVendedorConPasswordProtegida() {

        UsuarioRequest request =
                datos(EMAIL, "clave123", Rol.VENDEDOR);

        when(repository.findByEmail(EMAIL))
                .thenReturn(Optional.empty());

        when(passwordEncoder.encode("clave123"))
                .thenReturn("hash-simulado");

        when(repository.save(any(Usuario.class)))
                .thenAnswer(invocacion -> {

                    Usuario guardado = invocacion.getArgument(0);

                    guardado.setId(2L);

                    assertEquals(
                            "hash-simulado",
                            guardado.getPassword()
                    );

                    assertNotEquals(
                            "clave123",
                            guardado.getPassword()
                    );

                    return guardado;
                });

        UsuarioResponse resultado = service.crear(request);

        assertEquals(Long.valueOf(2), resultado.id());
        assertEquals(EMAIL, resultado.email());
        assertEquals(Rol.VENDEDOR, resultado.rol());
        assertEquals("Santiago", resultado.comuna());

        verify(passwordEncoder).encode("clave123");
        verify(repository).save(any(Usuario.class));
    }

    @Test
    void rechazarCreacionConEmailDuplicado() {

        when(repository.findByEmail(EMAIL))
                .thenReturn(Optional.of(usuario()));

        assertThrows(
                ConflictoException.class,
                () -> service.crear(
                        datos(EMAIL, "clave123", Rol.VENDEDOR)
                )
        );

        verify(repository, never()).save(any(Usuario.class));
        verifyNoInteractions(passwordEncoder);
    }

    @Test
    void actualizarUsuarioSinCambiarPassword() {

        Usuario existente = usuario();

        when(repository.findById(2L))
                .thenReturn(Optional.of(existente));

        when(repository.findByEmail(EMAIL))
                .thenReturn(Optional.of(existente));

        when(repository.save(existente))
                .thenReturn(existente);

        UsuarioResponse resultado = service.actualizar(
                2L,
                datos(EMAIL, null, Rol.CLIENTE),
                ADMIN
        );

        assertEquals(Rol.CLIENTE, resultado.rol());
        assertEquals("hash-existente", existente.getPassword());
        assertEquals("Apellido Prueba", resultado.apellidos());

        verifyNoInteractions(passwordEncoder);
        verify(repository).save(existente);
    }

    @Test
    void actualizarPasswordCorrectamente() {

        Usuario existente = usuario();

        when(repository.findById(2L))
                .thenReturn(Optional.of(existente));

        when(repository.findByEmail(EMAIL))
                .thenReturn(Optional.of(existente));

        when(passwordEncoder.encode("nueva123"))
                .thenReturn("nuevo-hash-simulado");

        when(repository.save(existente))
                .thenReturn(existente);

        service.actualizar(
                2L,
                datos(EMAIL, "nueva123", Rol.VENDEDOR),
                ADMIN
        );

        assertEquals(
                "nuevo-hash-simulado",
                existente.getPassword()
        );

        verify(passwordEncoder).encode("nueva123");
        verify(repository).save(existente);
    }

    @Test
    void rechazarActualizacionConEmailDuplicado() {

        Usuario existente = usuario();

        Usuario otro = new Usuario(
                3L,
                "Otro Usuario",
                "otro@techstore.cl",
                "otro-hash",
                Rol.CLIENTE
        );

        when(repository.findById(2L))
                .thenReturn(Optional.of(existente));

        when(repository.findByEmail("otro@techstore.cl"))
                .thenReturn(Optional.of(otro));

        assertThrows(
                ConflictoException.class,
                () -> service.actualizar(
                        2L,
                        datos(
                                "otro@techstore.cl",
                                null,
                                Rol.VENDEDOR
                        ),
                        ADMIN
                )
        );

        assertEquals(EMAIL, existente.getEmail());

        verify(repository, never()).save(any(Usuario.class));
    }

    @Test
    void impedirQueAdminQuiteSuPropioRol() {

        Usuario administrador = new Usuario(
                1L,
                "Administrador",
                ADMIN,
                "hash-admin",
                Rol.ADMIN
        );

        when(repository.findById(1L))
                .thenReturn(Optional.of(administrador));

        assertThrows(
                ConflictoException.class,
                () -> service.actualizar(
                        1L,
                        datos(ADMIN, null, Rol.CLIENTE),
                        ADMIN
                )
        );

        assertEquals(Rol.ADMIN, administrador.getRol());

        verify(repository, never()).save(any(Usuario.class));
    }

    @Test
    void eliminarUsuarioCorrectamente() {

        Usuario existente = usuario();

        when(repository.findById(2L))
                .thenReturn(Optional.of(existente));

        assertDoesNotThrow(
                () -> service.eliminar(2L, ADMIN)
        );

        verify(repository).delete(existente);
    }

    @Test
    void impedirQueAdminElimineSuPropiaCuenta() {

        Usuario administrador = new Usuario(
                1L,
                "Administrador",
                ADMIN,
                "hash-admin",
                Rol.ADMIN
        );

        when(repository.findById(1L))
                .thenReturn(Optional.of(administrador));

        assertThrows(
                ConflictoException.class,
                () -> service.eliminar(1L, ADMIN)
        );

        verify(repository, never()).delete(any(Usuario.class));
    }

    @Test
    void rechazarEliminacionDeUsuarioInexistente() {

        when(repository.findById(999L))
                .thenReturn(Optional.empty());

        assertThrows(
                RecursoNoEncontradoException.class,
                () -> service.eliminar(999L, ADMIN)
        );

        verify(repository, never()).delete(any(Usuario.class));
    }

    @Test
    void rechazarActualizacionDeUsuarioInexistente() {

        when(repository.findById(999L))
                .thenReturn(Optional.empty());

        assertThrows(
                RecursoNoEncontradoException.class,
                () -> service.actualizar(
                        999L,
                        datos(EMAIL, null, Rol.CLIENTE),
                        ADMIN
                )
        );

        verify(repository, never()).save(any(Usuario.class));
    }
}
