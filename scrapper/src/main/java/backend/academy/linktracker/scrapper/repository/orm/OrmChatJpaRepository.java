package backend.academy.linktracker.scrapper.repository.orm;

import org.springframework.data.jpa.repository.JpaRepository;

public interface OrmChatJpaRepository extends JpaRepository<ChatEntity, Long> {}
