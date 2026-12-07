package cl.security.token.repository;

import cl.security.token.model.RecuperacionContrasena;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;
import java.util.List;

public interface RecuperacionContrasenaRepository extends JpaRepository<RecuperacionContrasena, Long> {
    Optional<RecuperacionContrasena> findFirstByUsuarioIdAndUtilizadoFalseOrderByIdDesc(Long usuarioId);
    List<RecuperacionContrasena> findByUsuarioIdAndUtilizadoFalse(Long usuarioId);
    Optional<RecuperacionContrasena> findFirstByUsuarioIdOrderByIdDesc(Long usuarioId);
}