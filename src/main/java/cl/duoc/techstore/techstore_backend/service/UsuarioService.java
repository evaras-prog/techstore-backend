package cl.duoc.techstore.techstore_backend.service;

import cl.duoc.techstore.techstore_backend.dto.UsuarioRequest;
import cl.duoc.techstore.techstore_backend.dto.UsuarioResponse;
import cl.duoc.techstore.techstore_backend.exception.ConflictoException;
import cl.duoc.techstore.techstore_backend.exception.RecursoNoEncontradoException;
import cl.duoc.techstore.techstore_backend.model.Rol;
import cl.duoc.techstore.techstore_backend.model.Usuario;
import cl.duoc.techstore.techstore_backend.repository.UsuarioRepository;

import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class UsuarioService {

    private final UsuarioRepository usuarioRepository;
    private final PasswordEncoder passwordEncoder;

    public List<UsuarioResponse> listar() {
        return usuarioRepository.findAll()
                .stream()
                .map(UsuarioResponse::desde)
                .toList();
    }

    public UsuarioResponse buscarPorId(Long id) {
        return UsuarioResponse.desde(buscarEntidad(id));
    }

    @Transactional
    public UsuarioResponse crear(UsuarioRequest datos) {

        validarEmailDisponible(datos.email().trim(), null);

        Usuario usuario = new Usuario();

        aplicarDatos(usuario, datos);

        usuario.setPassword(
                passwordEncoder.encode(datos.password())
        );

        Usuario guardado = usuarioRepository.save(usuario);

        return UsuarioResponse.desde(guardado);
    }

    @Transactional
    public UsuarioResponse actualizar(
            Long id,
            UsuarioRequest datos,
            String emailAutenticado) {

        Usuario usuario = buscarEntidad(id);

        if (usuario.getEmail().equalsIgnoreCase(emailAutenticado)
                && datos.rol() != Rol.ADMIN) {

            throw new ConflictoException(
                    "No puedes quitar tu propio rol de administrador"
            );
        }

        validarEmailDisponible(datos.email().trim(), id);

        aplicarDatos(usuario, datos);

        if (datos.password() != null) {
            usuario.setPassword(
                    passwordEncoder.encode(datos.password())
            );
        }

        Usuario actualizado = usuarioRepository.save(usuario);

        return UsuarioResponse.desde(actualizado);
    }

    @Transactional
    public void eliminar(Long id, String emailAutenticado) {

        Usuario usuario = buscarEntidad(id);

        if (usuario.getEmail().equalsIgnoreCase(emailAutenticado)) {
            throw new ConflictoException(
                    "No puedes eliminar tu propia cuenta"
            );
        }

        usuarioRepository.delete(usuario);
    }

    private Usuario buscarEntidad(Long id) {

        return usuarioRepository.findById(id)
                .orElseThrow(() -> new RecursoNoEncontradoException(
                        "Usuario no encontrado: " + id
                ));
    }

    private void validarEmailDisponible(String email, Long idActual) {

        usuarioRepository.findByEmail(email)
                .filter(otro -> !otro.getId().equals(idActual))
                .ifPresent(otro -> {
                    throw new ConflictoException(
                            "El email ya esta registrado: " + email
                    );
                });
    }

    private void aplicarDatos(
            Usuario usuario,
            UsuarioRequest datos) {

        usuario.setNombre(datos.nombre().trim());
        usuario.setEmail(datos.email().trim());
        usuario.setRol(datos.rol());
        usuario.setRun(datos.run());
        usuario.setApellidos(datos.apellidos());
        usuario.setRegion(datos.region());
        usuario.setComuna(datos.comuna());
        usuario.setDireccion(datos.direccion());
    }
}
