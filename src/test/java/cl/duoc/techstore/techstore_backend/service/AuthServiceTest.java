package cl.duoc.techstore.techstore_backend.service;

import cl.duoc.techstore.techstore_backend.dto.AuthResponse;
import cl.duoc.techstore.techstore_backend.dto.LoginRequest;
import cl.duoc.techstore.techstore_backend.dto.RegistroRequest;
import cl.duoc.techstore.techstore_backend.exception.ConflictoException;
import cl.duoc.techstore.techstore_backend.exception.CredencialesInvalidasException;
import cl.duoc.techstore.techstore_backend.model.Rol;
import cl.duoc.techstore.techstore_backend.model.Usuario;
import cl.duoc.techstore.techstore_backend.repository.UsuarioRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

// Pruebas unitarias: el repositorio y el JWT se simulan, no se usa base de datos.
@ExtendWith(MockitoExtension.class)
class AuthServiceTest {

    @Mock
    private UsuarioRepository usuarioRepository;

    @Mock
    private JwtService jwtService;

    private final PasswordEncoder passwordEncoder = new BCryptPasswordEncoder();

    private AuthService authService;

    @BeforeEach
    void preparar() {
        authService = new AuthService(usuarioRepository, passwordEncoder, jwtService);
    }

    private Usuario usuarioGuardado() {
        return new Usuario(1L, "Ana", "ana@correo.cl",
                passwordEncoder.encode("123456"), Rol.CLIENTE);
    }

    @Test
    void registrarCreaUnClienteConLaClaveCifrada() {
        when(jwtService.generarToken(any())).thenReturn("token");

        AuthResponse respuesta = authService.registrar(new RegistroRequest(
                "Ana", "ana@correo.cl", "123456", "111111111", "Pérez",
                "Región Metropolitana de Santiago", "Santiago", "Alameda 123"));

        ArgumentCaptor<Usuario> captor = ArgumentCaptor.forClass(Usuario.class);
        verify(usuarioRepository).save(captor.capture());
        Usuario guardado = captor.getValue();
        assertThat(guardado.getRol()).isEqualTo(Rol.CLIENTE);
        assertThat(guardado.getPassword()).isNotEqualTo("123456");
        assertThat(passwordEncoder.matches("123456", guardado.getPassword())).isTrue();
        assertThat(respuesta.token()).isEqualTo("token");
        assertThat(respuesta.rol()).isEqualTo("CLIENTE");
        assertThat(guardado.getRun()).isEqualTo("111111111");
        assertThat(respuesta.apellidos()).isEqualTo("Pérez");
        assertThat(respuesta.region()).isEqualTo("Región Metropolitana de Santiago");
        assertThat(respuesta.comuna()).isEqualTo("Santiago");
        assertThat(respuesta.direccion()).isEqualTo("Alameda 123");
    }

    @Test
    void registrarRechazaUnEmailRepetido() {
        when(usuarioRepository.existsByEmail("ana@correo.cl")).thenReturn(true);

        assertThatThrownBy(() -> authService.registrar(
                new RegistroRequest("Ana", "ana@correo.cl", "123456", null, null, null, null, null)))
                .isInstanceOf(ConflictoException.class);

        verify(usuarioRepository, never()).save(any());
    }

    @Test
    void loginConDatosCorrectosDevuelveElToken() {
        when(usuarioRepository.findByEmail("ana@correo.cl"))
                .thenReturn(Optional.of(usuarioGuardado()));
        when(jwtService.generarToken(any())).thenReturn("token");

        AuthResponse respuesta = authService.login(new LoginRequest("ana@correo.cl", "123456"));

        assertThat(respuesta.token()).isEqualTo("token");
        assertThat(respuesta.email()).isEqualTo("ana@correo.cl");
    }

    @Test
    void loginRechazaUnaClaveIncorrecta() {
        when(usuarioRepository.findByEmail("ana@correo.cl"))
                .thenReturn(Optional.of(usuarioGuardado()));

        assertThatThrownBy(() -> authService.login(new LoginRequest("ana@correo.cl", "otra-clave")))
                .isInstanceOf(CredencialesInvalidasException.class)
                .hasMessage("Credenciales inválidas");

        verify(jwtService, never()).generarToken(any());
    }

    @Test
    void loginRechazaUnEmailDesconocidoConElMismoMensaje() {
        when(usuarioRepository.findByEmail("nadie@correo.cl")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> authService.login(new LoginRequest("nadie@correo.cl", "123456")))
                .isInstanceOf(CredencialesInvalidasException.class)
                .hasMessage("Credenciales inválidas");
    }

    @Test
    void refrescarEntregaUnTokenNuevo() {
        when(usuarioRepository.findByEmail("ana@correo.cl"))
                .thenReturn(Optional.of(usuarioGuardado()));
        when(jwtService.generarToken(any())).thenReturn("token-nuevo");

        AuthResponse respuesta = authService.refrescar("ana@correo.cl");

        assertThat(respuesta.token()).isEqualTo("token-nuevo");
    }

    @Test
    void refrescarRechazaUnUsuarioQueYaNoExiste() {
        when(usuarioRepository.findByEmail("ana@correo.cl")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> authService.refrescar("ana@correo.cl"))
                .isInstanceOf(CredencialesInvalidasException.class);
    }
}
