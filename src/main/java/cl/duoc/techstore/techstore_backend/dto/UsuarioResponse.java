package cl.duoc.techstore.techstore_backend.dto;

import cl.duoc.techstore.techstore_backend.model.Rol;
import cl.duoc.techstore.techstore_backend.model.Usuario;

public record UsuarioResponse(
        Long id,
        String nombre,
        String email,
        Rol rol,
        String run,
        String apellidos,
        String region,
        String comuna,
        String direccion
) {

    public static UsuarioResponse desde(Usuario usuario) {
        return new UsuarioResponse(
                usuario.getId(),
                usuario.getNombre(),
                usuario.getEmail(),
                usuario.getRol(),
                usuario.getRun(),
                usuario.getApellidos(),
                usuario.getRegion(),
                usuario.getComuna(),
                usuario.getDireccion()
        );
    }
}
