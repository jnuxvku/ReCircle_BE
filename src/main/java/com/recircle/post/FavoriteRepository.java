package com.recircle.post;

import java.util.Collection;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface FavoriteRepository extends JpaRepository<Favorite, String> {
    List<Favorite> findByPostIdIn(Collection<String> postIds);
}
