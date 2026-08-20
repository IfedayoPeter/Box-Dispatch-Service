package com.example.boxservice.repository;

import com.example.boxservice.domain.Box;
import com.example.boxservice.domain.BoxState;
import java.util.List;
import java.util.Optional;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface BoxRepository extends JpaRepository<Box, Long> {
    Optional<Box> findByTxref(String txref);

    boolean existsByTxref(String txref);

    // Pessimistic: @Version never fires here, so concurrent loads could overfill the box.
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select b from Box b where b.txref = :txref")
    Optional<Box> findByTxrefForUpdate(@Param("txref") String txref);

    @Query("""
            select b from Box b
            where b.state in :states
              and b.batteryCapacity >= :minBattery
              and (select coalesce(sum(i.weight), 0) from Item i where i.box = b) < b.weightLimit
            order by b.txref
            """)
    List<Box> findAvailableForLoading(List<BoxState> states, int minBattery);
}
