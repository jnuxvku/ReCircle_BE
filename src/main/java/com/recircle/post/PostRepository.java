package com.recircle.post;

import jakarta.persistence.LockModeType;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;

public interface PostRepository extends JpaRepository<Post, String> {
    List<Post> findByStatusInOrderByCreatedAtDesc(Collection<PostStatus> statuses);

    List<Post> findByGiverIdOrderByCreatedAtDesc(String giverId);

    /** Locks the row, so two collectors cannot reserve the same post at once. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select p from Post p where p.id = :id")
    Optional<Post> findForUpdate(String id);

    /** Ordered, so overlapping drop-offs lock rows in the same order and cannot deadlock. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select p from Post p where p.id in :ids order by p.id")
    List<Post> findAllForUpdate(Collection<String> ids);
}
