package cl.duoc.techstore.techstore_backend.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

import java.util.List;

public record BoletaRequest(

        @NotEmpty(message = "La compra debe contener productos")
        @Size(max = 100, message = "La compra admite hasta 100 lineas")
        List<@NotNull @Valid DetalleRequest> detalles
) {

    public record DetalleRequest(

            @NotNull(message = "El ID del producto es obligatorio")
            @Positive(message = "El ID del producto debe ser positivo")
            Long productoId,

            @NotNull(message = "La cantidad es obligatoria")
            @Positive(message = "La cantidad debe ser mayor a cero")
            Integer cantidad
    ) {
    }
}
