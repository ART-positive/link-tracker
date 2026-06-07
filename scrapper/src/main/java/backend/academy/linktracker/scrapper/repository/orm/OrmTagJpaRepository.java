package backend.academy.linktracker.scrapper.repository.orm;

import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface OrmTagJpaRepository extends JpaRepository<TagEntity, Long> {
    Optional<TagEntity> findByName(String name);
}
