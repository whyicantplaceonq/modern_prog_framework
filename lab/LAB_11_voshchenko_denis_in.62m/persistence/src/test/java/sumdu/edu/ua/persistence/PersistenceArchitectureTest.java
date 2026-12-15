package sumdu.edu.ua.persistence;

import com.tngtech.archunit.core.importer.ClassFileImporter;
import com.tngtech.archunit.core.importer.ImportOption;
import org.junit.jupiter.api.Test;
import sumdu.edu.ua.core.port.CatalogRepositoryPort;
import sumdu.edu.ua.core.port.CommentRepositoryPort;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.classes;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;

class PersistenceArchitectureTest {
    @Test
    void repositoryImplementationsBelongToPersistence() {
        var imported = new ClassFileImporter().withImportOption(new ImportOption.DoNotIncludeTests()).importPackages("sumdu.edu.ua");
        classes().that().implement(CatalogRepositoryPort.class).or().implement(CommentRepositoryPort.class)
                .or().haveSimpleNameEndingWith("Dao").or().haveSimpleNameEndingWith("DAO")
                .should().resideInAPackage("..persistence..").check(imported);
    }

    @Test
    void persistenceIsIndependentOfWeb() {
        var imported = new ClassFileImporter().withImportOption(new ImportOption.DoNotIncludeTests()).importPackages("sumdu.edu.ua.persistence");
        noClasses().should().dependOnClassesThat().resideInAnyPackage("..web..", "jakarta.servlet..", "java.sql..", "org.springframework.jdbc..").check(imported);
    }
}
