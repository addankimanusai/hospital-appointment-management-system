package com.careconnect.repository;

import com.careconnect.entity.AvailabilitySlot;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;
import jakarta.persistence.LockModeType;
import java.time.LocalDateTime;
import java.util.*;

public interface AvailabilitySlotRepository extends JpaRepository<AvailabilitySlot, Long>, JpaSpecificationExecutor<AvailabilitySlot> {
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select s from AvailabilitySlot s where s.id = :id")
    Optional<AvailabilitySlot> lockById(@Param("id") Long id);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<AvailabilitySlot> findByDoctorIdAndStartsAt(Long doctorId, LocalDateTime startsAt);

    @Query("select s from AvailabilitySlot s where s.doctor.id = :doctorId and s.active = true and s.startsAt > :now and not exists (select a.id from Appointment a where a.reservedSlot = s) order by s.startsAt")
    List<AvailabilitySlot> available(@Param("doctorId") Long doctorId, @Param("now") LocalDateTime now);
}

