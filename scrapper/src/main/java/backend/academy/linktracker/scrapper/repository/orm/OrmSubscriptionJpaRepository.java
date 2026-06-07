package backend.academy.linktracker.scrapper.repository.orm;

import java.util.List;
import java.util.Optional;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface OrmSubscriptionJpaRepository extends JpaRepository<SubscriptionEntity, Long> {
    @EntityGraph(attributePaths = {"link", "tags"})
    List<SubscriptionEntity> findByChat_IdOrderById(Long chatId);

    boolean existsByChat_IdAndLink_Id(Long chatId, Long linkId);

    long countByLink_Id(Long linkId);

    Optional<SubscriptionEntity> findByChat_IdAndLink_Url(Long chatId, String url);

    @EntityGraph(attributePaths = {"chat", "link", "tags"})
    @Query("select s from SubscriptionEntity s order by s.link.lastUpdate, s.id")
    List<SubscriptionEntity> findTracked(Pageable pageable);
}
