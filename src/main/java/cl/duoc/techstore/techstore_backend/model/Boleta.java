package cl.duoc.techstore.techstore_backend.model;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

@Entity
@Table(name = "boleta")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Boleta {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @JsonIgnore
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "usuario_id", nullable = false)
    private Usuario usuario;

    @Column(nullable = false)
    private Instant fecha;

    @Column(nullable = false)
    private Long total = 0L;

    @OneToMany(
            mappedBy = "boleta",
            cascade = CascadeType.PERSIST
    )
    @OrderBy("id ASC")
    private List<DetalleBoleta> detalles = new ArrayList<>();

    public Boleta(Usuario usuario) {

        this.usuario = Objects.requireNonNull(usuario);
        this.fecha = Instant.now();
    }

    public void agregarDetalle(
            Producto producto,
            int cantidad,
            int precioUnitario) {

        DetalleBoleta detalle = new DetalleBoleta(
                this,
                producto,
                cantidad,
                precioUnitario
        );

        long nuevoTotal = Math.addExact(
                this.total,
                detalle.getSubtotal()
        );

        this.detalles.add(detalle);
        this.total = nuevoTotal;
    }
}
