package cl.duoc.techstore.techstore_backend.model;

import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.Column;
import jakarta.validation.constraints.AssertTrue;

@Entity
@Getter
@Setter
@NoArgsConstructor
public class Producto {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @NotBlank(message = "El código es obligatorio")
    @Column(unique = true)
    private String codigo;

    @NotBlank(message = "El nombre es obligatorio")
    private String nombre;

    @NotNull(message = "El precio es obligatorio")
    @Min(value = 1, message = "El precio debe ser mayor a 0")
    private Integer precio;

    @NotNull(message = "El stock es obligatorio")
    @Min(value = 0, message = "El stock no puede ser negativo")
    private Integer stock;

    @NotNull(message = "La categoría es obligatoria")
    @ManyToOne
    @JoinColumn(name = "categoria_id", nullable = false)
    private Categoria categoria;

    @Column(length = 1000)
    private String descripcion;

    private String imagen;

    @Min(value = 0, message = "El stock crítico no puede ser negativo")
    private Integer stockCritico = 0;

    private boolean oferta;

    @Min(value = 0, message = "El precio de oferta no puede ser negativo")
    private Integer precioOferta = 0;

    @JsonIgnore
    @AssertTrue(message = "En oferta, el precio de oferta debe ser mayor a 0 y menor al precio")
    public boolean isPrecioOfertaValido() {
        if (!oferta) {
            return true;
        }
        return precioOferta != null && precio != null
                && precioOferta > 0 && precioOferta < precio;
    }
}