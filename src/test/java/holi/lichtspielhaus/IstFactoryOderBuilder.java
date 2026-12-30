package holi.lichtspielhaus;

import com.tngtech.archunit.base.DescribedPredicate;
import com.tngtech.archunit.core.domain.JavaClass;
import com.tngtech.archunit.core.domain.JavaMethod;

/** Trifft zu, wenn die Methode den eigenen Typ (auch als Array wie {@code values()}) oder einen Builder liefert. */
class IstFactoryOderBuilder extends DescribedPredicate<JavaMethod> {

    IstFactoryOderBuilder() {
        super("den eigenen Typ oder einen Builder liefern");
    }

    @Override
    public boolean test(JavaMethod methode) {
        JavaClass ergebnis = methode.getRawReturnType().getBaseComponentType();
        return ergebnis.equals(methode.getOwner()) || ergebnis.getSimpleName().endsWith("Builder");
    }
}
