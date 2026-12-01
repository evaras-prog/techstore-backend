package cl.duoc.techstore.techstore_backend.dto;

import cl.duoc.techstore.techstore_backend.model.Boleta;
import cl.duoc.techstore.techstore_backend.model.DetalleBoleta;

import java.time.Instant;
import java.util.List;

public record BoletaResponse(

        Long id,
        Long usuarioId,
        String usuarioNombre,
        String usuarioEmail,
        Instant fecha,
        Long total,
        List<DetalleResponse> detalles
) {

    public static BoletaResponse desde(Boleta boleta) {

        return new BoletaResponse(
                boleta.getId(),
                boleta.getUsuario().getId(),
                boleta.getUsuario().getNombre(),
                boleta.getUsuario().getEmail(),
                boleta.getFecha(),
                boleta.getTotal(),
                boleta.getDetalles()
                        .stream()
                        .map(DetalleResponse::desde)
                        .toList()
        );
    }

    public record DetalleResponse(

            Long id,
            Long productoId,
            String nombreProducto,
            Integer cantidad,
            Integer precioUnitario,
            Long subtotal
    ) {

        public static DetalleResponse desde(
                DetalleBoleta detalle) {

            return new DetalleResponse(
                    detalle.getId(),
                    detalle.getProducto().getId(),
                    detalle.getNombreProducto(),
                    detalle.getCantidad(),
                    detalle.getPrecioUnitario(),
                    detalle.getSubtotal()
            );
        }
    }
}
