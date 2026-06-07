package backend.academy.linktracker.scrapper.repository.orm;

import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface OrmLinkJpaRepository extends JpaRepository<LinkEntity, Long> {
    Optional<LinkEntity> findByUrl(String url);
}
