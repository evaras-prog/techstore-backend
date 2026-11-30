package cl.duoc.techstore.techstore_backend.service;

import cl.duoc.techstore.techstore_backend.model.Rol;
import cl.duoc.techstore.techstore_backend.model.Usuario;
import org.junit.jupiter.api.Test;

import java.util.Base64;

import static org.assertj.core.api.Assertions.assertThat;

// Generación y verificación del token, con claves creadas solo para la prueba.
class JwtServiceTest {

    private static final String CLAVE = claveDePrueba('a');
    private static final String OTRA_CLAVE = claveDePrueba('b');
    private static final long UNA_HORA = 3_600_000;

    private final Usuario usuario = new Usuario(1L, "Ana", "ana@correo.cl", "hash", Rol.CLIENTE);

    private static String claveDePrueba(char relleno) {
        return Base64.getEncoder().encodeToString(String.valueOf(relleno).repeat(48).getBytes());
    }

    @Test
    void elTokenGeneradoEsValidoYContieneElEmail() {
        JwtService jwt = new JwtService(CLAVE, UNA_HORA);

        String token = jwt.generarToken(usuario);

        assertThat(jwt.esValido(token)).isTrue();
        assertThat(jwt.extraerEmail(token)).isEqualTo("ana@correo.cl");
    }

    @Test
    void rechazaUnTokenAlterado() {
        JwtService jwt = new JwtService(CLAVE, UNA_HORA);
        String[] partes = jwt.generarToken(usuario).split("\\.");
        String otroContenido = Base64.getUrlEncoder().withoutPadding()
                .encodeToString("{\"sub\":\"admin@techstore.cl\"}".getBytes());

        String alterado = partes[0] + "." + otroContenido + "." + partes[2];

        assertThat(jwt.esValido(alterado)).isFalse();
    }

    @Test
    void rechazaUnTokenFirmadoConOtraClave() {
        String ajeno = new JwtService(OTRA_CLAVE, UNA_HORA).generarToken(usuario);

        assertThat(new JwtService(CLAVE, UNA_HORA).esValido(ajeno)).isFalse();
    }

    @Test
    void rechazaUnTokenVencido() {
        JwtService jwt = new JwtService(CLAVE, -1_000);

        assertThat(jwt.esValido(jwt.generarToken(usuario))).isFalse();
    }

    @Test
    void rechazaTextoQueNoEsUnToken() {
        JwtService jwt = new JwtService(CLAVE, UNA_HORA);

        assertThat(jwt.esValido("esto-no-es-un-token")).isFalse();
        assertThat(jwt.esValido("")).isFalse();
    }
}
