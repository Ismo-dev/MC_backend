package odk.malicompetences.backend.common.idempotence;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

public interface RequeteIdempotenteRepository extends JpaRepository<RequeteIdempotente, String> {

    @Modifying
    @Transactional
    @Query("delete from RequeteIdempotente r where r.creeLe < :avant")
    int purger(@Param("avant") LocalDateTime avant);
}
