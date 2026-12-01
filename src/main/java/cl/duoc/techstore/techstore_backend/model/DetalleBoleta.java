package cl.duoc.techstore.techstore_backend.model;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.util.Objects;

@Entity
@Table(name = "detalle_boleta")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class DetalleBoleta {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @JsonIgnore
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "boleta_id", nullable = false)
    private Boleta boleta;

    @JsonIgnore
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "producto_id", nullable = false)
    private Producto producto;

    @Column(name = "nombre_producto", nullable = false)
    private String nombreProducto;

    @Column(nullable = false)
    private Integer cantidad;

    @Column(name = "precio_unitario", nullable = false)
    private Integer precioUnitario;

    @Column(nullable = false)
    private Long subtotal;

    DetalleBoleta(
            Boleta boleta,
            Producto producto,
            int cantidad,
            int precioUnitario) {

        if (cantidad <= 0) {
            throw new IllegalArgumentException(
                    "La cantidad debe ser mayor a cero"
            );
        }

        if (precioUnitario <= 0) {
            throw new IllegalArgumentException(
                    "El precio unitario debe ser mayor a cero"
            );
        }

        this.boleta = Objects.requireNonNull(boleta);
        this.producto = Objects.requireNonNull(producto);

        this.nombreProducto = Objects.requireNonNull(
                producto.getNombre()
        );

        this.cantidad = cantidad;
        this.precioUnitario = precioUnitario;

        this.subtotal = Math.multiplyExact(
                (long) cantidad,
                (long) precioUnitario
        );
    }
}
