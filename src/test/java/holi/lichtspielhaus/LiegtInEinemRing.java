package holi.lichtspielhaus;

import com.tngtech.archunit.base.DescribedPredicate;
import com.tngtech.archunit.core.domain.JavaClass;
import com.tngtech.archunit.core.domain.JavaPackage;
import java.util.Optional;
import java.util.stream.Stream;
import org.jmolecules.architecture.onion.simplified.ApplicationRing;
import org.jmolecules.architecture.onion.simplified.DomainRing;
import org.jmolecules.architecture.onion.simplified.InfrastructureRing;

/** Trifft zu, wenn das Paket der Klasse oder eines seiner Oberpakete als Ring markiert ist. */
class LiegtInEinemRing extends DescribedPredicate<JavaClass> {

    LiegtInEinemRing() {
        super("in einem Ring liegen");
    }

    @Override
    public boolean test(JavaClass klasse) {
        return Stream.iterate(Optional.of(klasse.getPackage()), Optional::isPresent, paket -> paket.get().getParent())
                .map(Optional::get)
                .anyMatch(this::istRing);
    }

    private boolean istRing(JavaPackage paket) {
        return paket.isAnnotatedWith(DomainRing.class)
                || paket.isAnnotatedWith(ApplicationRing.class)
                || paket.isAnnotatedWith(InfrastructureRing.class);
    }
}
