package com.recircle.post;

import java.util.Collection;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface PhotoRepository extends JpaRepository<Photo, String> {
    record Ref(String id, String refId) {}

    /** Ids only: loading the image bytes for a list would be slow. */
    @Query("select new com.recircle.post.PhotoRepository$Ref(p.id, p.refId) from Photo p "
            + "where p.kind = :kind and p.refId in :refIds order by p.idx")
    List<Ref> findRefs(Photo.Kind kind, Collection<String> refIds);
}
