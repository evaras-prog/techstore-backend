package cl.duoc.techstore.techstore_backend.controller;

import cl.duoc.techstore.techstore_backend.dto.BoletaRequest;
import cl.duoc.techstore.techstore_backend.dto.BoletaResponse;
import cl.duoc.techstore.techstore_backend.service.BoletaService;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/boletas")
@RequiredArgsConstructor
@Tag(
        name = "Boletas",
        description = "Registro y consulta de compras"
)
public class BoletaController {

    private final BoletaService boletaService;

    @GetMapping
    @Operation(
            summary = "Listar todas las boletas",
            description = "Disponible para ADMIN y VENDEDOR"
    )
    @ApiResponse(responseCode = "200", description = "Listado obtenido")
    @ApiResponse(responseCode = "401", description = "No autenticado")
    @ApiResponse(responseCode = "403", description = "Acceso denegado")
    public List<BoletaResponse> listar() {

        return boletaService.listar();
    }

    @GetMapping("/{id}")
    @Operation(
            summary = "Consultar una boleta por ID",
            description = "Disponible para ADMIN y VENDEDOR"
    )
    @ApiResponse(responseCode = "200", description = "Boleta encontrada")
    @ApiResponse(responseCode = "401", description = "No autenticado")
    @ApiResponse(responseCode = "403", description = "Acceso denegado")
    @ApiResponse(responseCode = "404", description = "Boleta no encontrada")
    public BoletaResponse buscarPorId(
            @PathVariable Long id) {

        return boletaService.buscarPorId(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(
            summary = "Registrar una compra",
            description = """
                    Disponible para ADMIN y CLIENTE.
                    Identifica al comprador mediante JWT,
                    calcula los precios en el servidor
                    y descuenta stock de forma transaccional.
                    """
    )
    @ApiResponse(responseCode = "201", description = "Compra registrada")
    @ApiResponse(responseCode = "400", description = "Datos invalidos")
    @ApiResponse(responseCode = "401", description = "No autenticado")
    @ApiResponse(responseCode = "403", description = "Acceso denegado")
    @ApiResponse(responseCode = "404", description = "Producto o usuario no encontrado")
    @ApiResponse(responseCode = "409", description = "Conflicto en la compra o stock insuficiente")
    public BoletaResponse crear(
            @Valid @RequestBody BoletaRequest request,
            Authentication autenticacion) {

        return boletaService.crear(
                request,
                autenticacion.getName()
        );
    }
}
