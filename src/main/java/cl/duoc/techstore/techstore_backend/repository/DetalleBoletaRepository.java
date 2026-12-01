package cl.duoc.techstore.techstore_backend.repository;

import cl.duoc.techstore.techstore_backend.model.DetalleBoleta;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface DetalleBoletaRepository
        extends JpaRepository<DetalleBoleta, Long> {

    List<DetalleBoleta> findByBoletaIdOrderByIdAsc(Long boletaId);
}
