package holi.lichtspielhaus;

import org.junit.jupiter.api.Test;
import org.springframework.modulith.core.ApplicationModules;
import org.springframework.modulith.docs.Documenter;

class DocumentationTests {

    ApplicationModules modules = ApplicationModules.of(ReservierungApplication.class);

    @Test
    void writeDocumentationSnippets() {
        new Documenter(modules)
                .writeModulesAsPlantUml()            // Gesamtübersicht aller Module
                .writeIndividualModulesAsPlantUml(); // Detaildiagramm pro Modul
    }
}
