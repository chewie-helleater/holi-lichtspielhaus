package holi.lichtspielhaus.reservierung.infrastructure.persistence;

import holi.lichtspielhaus.reservierung.domain.ReservierungStatus;
import jakarta.persistence.CollectionTable;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.Table;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "reservierung")
@Getter
@Setter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
class ReservierungJpaEntity {

    @Id
    private UUID id;

    private UUID vorstellungId;

    private String tokenHash;

    @Enumerated(EnumType.STRING)
    private ReservierungStatus status;

    private Instant gueltigBis;

    // Ab hier bis zu den Plätzen: leer, solange nur reserviert ist

    private String name;

    private LocalDate geburtsdatum;

    private String email;

    private String telefonnummer;

    private Boolean agb;

    private Boolean datenschutz;

    private Boolean newsletter;

    // Liste statt Menge: Hibernate fügt in dieser Reihenfolge ein, das verhindert Deadlocks
    @ElementCollection
    @CollectionTable(name = "reservierung_platz", joinColumns = @JoinColumn(name = "reservierung_id"))
    private List<BelegterPlatz> plaetze;
}
