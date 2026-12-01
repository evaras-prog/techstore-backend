package cl.duoc.techstore.techstore_backend.controller;

import cl.duoc.techstore.techstore_backend.dto.UsuarioRequest;
import cl.duoc.techstore.techstore_backend.dto.UsuarioResponse;
import cl.duoc.techstore.techstore_backend.service.UsuarioService;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.groups.Default;
import lombok.RequiredArgsConstructor;

import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/usuarios")
@RequiredArgsConstructor
@Tag(name = "Usuarios", description = "Administracion de usuarios del sistema")
public class UsuarioController {

    private final UsuarioService usuarioService;

    @GetMapping
    @Operation(summary = "Listar todos los usuarios")
    public List<UsuarioResponse> listar() {
        return usuarioService.listar();
    }

    @GetMapping("/{id}")
    @Operation(summary = "Buscar usuario por ID")
    public UsuarioResponse buscarPorId(@PathVariable Long id) {
        return usuarioService.buscarPorId(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Crear un usuario")
    public UsuarioResponse crear(
            @Validated({Default.class, UsuarioRequest.Crear.class})
            @RequestBody UsuarioRequest datos) {

        return usuarioService.crear(datos);
    }

    @PutMapping("/{id}")
    @Operation(summary = "Actualizar usuario y su rol")
    public UsuarioResponse actualizar(
            @PathVariable Long id,
            @Valid @RequestBody UsuarioRequest datos,
            Authentication autenticacion) {

        return usuarioService.actualizar(
                id,
                datos,
                autenticacion.getName()
        );
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Eliminar usuario")
    public void eliminar(
            @PathVariable Long id,
            Authentication autenticacion) {

        usuarioService.eliminar(
                id,
                autenticacion.getName()
        );
    }
}
