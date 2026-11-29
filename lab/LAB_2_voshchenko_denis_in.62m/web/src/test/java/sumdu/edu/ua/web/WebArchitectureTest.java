package sumdu.edu.ua.web;

import com.tngtech.archunit.core.domain.JavaClasses;
import com.tngtech.archunit.core.importer.ClassFileImporter;
import com.tngtech.archunit.core.importer.ImportOption;
import jakarta.servlet.http.HttpServlet;
import org.junit.jupiter.api.Test;
import sumdu.edu.ua.core.port.CatalogRepositoryPort;
import sumdu.edu.ua.core.port.CommentRepositoryPort;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.*;

class WebArchitectureTest {
    private static final JavaClasses APP = new ClassFileImporter()
            .withImportOption(new ImportOption.DoNotIncludeTests()).importPackages("sumdu.edu.ua");

    @Test void webUsesPortsWithoutKnowingJdbcImplementations() {
        noClasses().that().resideInAPackage("..web..")
                .should().dependOnClassesThat().resideInAPackage("..persistence..").check(APP);
    }

    @Test void controllersBelongToWeb() {
        classes().that().areAssignableTo(HttpServlet.class)
                .or().haveSimpleNameEndingWith("Servlet")
                .should().resideInAPackage("..web..").check(APP);
    }

    @Test void repositoriesAndDaosBelongToPersistence() {
        classes().that().implement(CatalogRepositoryPort.class)
                .or().implement(CommentRepositoryPort.class)
                .or().haveSimpleNameEndingWith("Repository")
                .or().haveSimpleNameEndingWith("Dao")
                .or().haveSimpleNameEndingWith("DAO")
                .should().resideInAPackage("..persistence..").check(APP);
    }
}
