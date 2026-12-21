package dev.miguelmarquez.reservas.appointment;

import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface AppointmentRepository extends JpaRepository<Appointment, UUID> {

    @Query("""
            select a from Appointment a
            join fetch a.service join fetch a.staff
            where a.startsAt >= :from and a.startsAt < :to
              and (:staffId is null or a.staff.id = :staffId)
            order by a.startsAt
            """)
    List<Appointment> findInRange(@Param("from") Instant from, @Param("to") Instant to,
                                  @Param("staffId") UUID staffId);
}
