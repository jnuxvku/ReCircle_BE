package com.recircle.pickup;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface PickupRepository extends JpaRepository<Pickup, String> {
    List<Pickup> findByPostIdInAndStatusNot(Collection<String> postIds, PickupStatus status);

    Optional<Pickup> findByPostIdAndStatusNot(String postId, PickupStatus status);

    List<Pickup> findByCollectorIdAndStatusNotOrderByPickupDateAscPickupTimeAsc(String collectorId, PickupStatus status);

    interface CollectorCount {
        String getCollectorId();
        int getCompleted();
    }

    @Query("select p.collector.id as collectorId, count(p) as completed from Pickup p "
            + "where p.status = com.recircle.pickup.PickupStatus.COMPLETED and p.collector.id in :collectorIds group by p.collector.id")
    List<CollectorCount> countCompletedByCollector(Collection<String> collectorIds);

    int countByCollectorIdAndStatus(String collectorId, PickupStatus status);

    /** Completed pickups the user gave or collected. */
    @Query("select p from Pickup p where p.status = com.recircle.pickup.PickupStatus.COMPLETED "
            + "and (p.collector.id = :userId or p.post.giver.id = :userId)")
    List<Pickup> findCompletedInvolving(String userId);
}
