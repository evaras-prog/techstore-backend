package cl.duoc.techstore.techstore_backend.repository;

import cl.duoc.techstore.techstore_backend.model.Categoria;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface CategoriaRepository extends JpaRepository<Categoria, Long> {

    Optional<Categoria> findFirstByNombre(String nombre);
}

