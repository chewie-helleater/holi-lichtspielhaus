package holi.lichtspielhaus.reservierung.infrastructure.persistence;

import jakarta.persistence.LockModeType;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

interface ReservierungJpaRepository extends JpaRepository<ReservierungJpaEntity, UUID> {

    // Jeweils eine Abfrage für beide Tabellen, sonst könnten Reservierung und Plätze aus verschiedenen Ständen stammen
    @Query("select r from ReservierungJpaEntity r join fetch r.plaetze where r.vorstellungId = :vorstellungId")
    List<ReservierungJpaEntity> findeZuVorstellung(UUID vorstellungId);

    @Query("select r from ReservierungJpaEntity r join fetch r.plaetze where r.id = :id")
    Optional<ReservierungJpaEntity> finde(UUID id);

    // Ohne join fetch: Die Sperre der Reservierung genügt, sonst würden unnötig auch ihre Plätze gesperrt
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select r from ReservierungJpaEntity r where r.id = :id")
    Optional<ReservierungJpaEntity> findeMitSperre(UUID id);

    // SQL statt JPQL: Hibernate würde zuerst und ohne Sperre die Plätze löschen, auch wenn die Reservierung
    // gerade gebucht wird. So löscht die Datenbank die Plätze erst mit der Reservierung.
    @Modifying(clearAutomatically = true)
    @Query(nativeQuery = true, value = """
            delete from reservierung
            where vorstellung_id = :vorstellungId and status = 'RESERVIERT' and gueltig_bis <= :jetzt
            """)
    void entferneAbgelaufene(UUID vorstellungId, Instant jetzt);
}
