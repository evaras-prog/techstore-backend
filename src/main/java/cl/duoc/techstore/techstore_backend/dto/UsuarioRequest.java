package cl.duoc.techstore.techstore_backend.dto;

import cl.duoc.techstore.techstore_backend.model.Rol;
import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.nio.charset.StandardCharsets;

public record UsuarioRequest(

        @NotBlank(message = "El nombre es obligatorio")
        @Size(max = 255)
        String nombre,

        @NotBlank(message = "El email es obligatorio")
        @Email(message = "El email no es valido")
        @Size(max = 255)
        String email,

        @NotBlank(
                groups = Crear.class,
                message = "La password es obligatoria al crear un usuario"
        )
        @Size(min = 6, message = "La password debe tener al menos 6 caracteres")
        String password,

        @NotNull(message = "El rol es obligatorio")
        Rol rol,

        @Size(max = 255)
        String run,

        @Size(max = 255)
        String apellidos,

        @Size(max = 255)
        String region,

        @Size(max = 255)
        String comuna,

        @Size(max = 255)
        String direccion
) {

    public interface Crear {
    }

    @JsonIgnore
    @AssertTrue(message = "La password no puede estar en blanco ni superar 72 bytes")
    public boolean isPasswordValida() {
        return password == null ||
                (!password.isBlank() &&
                password.getBytes(StandardCharsets.UTF_8).length <= 72);
    }
}
