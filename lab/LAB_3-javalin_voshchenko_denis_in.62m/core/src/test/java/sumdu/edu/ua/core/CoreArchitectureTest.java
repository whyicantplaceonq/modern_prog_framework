package sumdu.edu.ua.core;

import com.tngtech.archunit.core.importer.ClassFileImporter;
import com.tngtech.archunit.core.importer.ImportOption;
import org.junit.jupiter.api.Test;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;

class CoreArchitectureTest {
    @Test
    void coreUsesNoServletJdbcOrOuterModules() {
        var core = new ClassFileImporter().withImportOption(new ImportOption.DoNotIncludeTests())
                .importPackages("sumdu.edu.ua.core");
        noClasses().should().dependOnClassesThat().resideInAnyPackage(
                "java.sql..", "javax.sql..", "jakarta.servlet..", "javax.servlet..", "org.h2..",
                "sumdu.edu.ua.persistence..", "sumdu.edu.ua.web..").check(core);
    }
}
