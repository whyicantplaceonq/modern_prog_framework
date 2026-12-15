package sumdu.edu.ua.web;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;
import sumdu.edu.ua.core.service.CatalogService;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/**
 * Запускається лише коли SPRING_DATASOURCE_URL вказує на PostgreSQL (CI-сервіс або docker compose):
 * Flyway створює схему, Hibernate перевіряє її режимом validate, Actuator бачить БД.
 */
@EnabledIfEnvironmentVariable(named = "SPRING_DATASOURCE_URL", matches = "jdbc:postgresql:.*")
@SpringBootTest
@AutoConfigureMockMvc
class PostgresMigrationTest {
    @Autowired JdbcTemplate database;
    @Autowired CatalogService books;
    @Autowired MockMvc mvc;

    @Test void flywayAppliedAllMigrationsOnPostgres() {
        assertThat(database.queryForObject("select version()", String.class)).containsIgnoringCase("PostgreSQL");
        assertThat(database.queryForObject("select count(*) from flyway_schema_history where success", Integer.class)).isEqualTo(4);
        assertThat(database.queryForObject("select count(*) from books where id between 1 and 4", Integer.class)).isEqualTo(4);
    }

    @Test void catalogReadsSeedDataThroughJpaValidateMode() {
        assertThat(books.list("ЛІСОВА", 0, 1, "pubYear,desc").total()).isEqualTo(1);
    }

    @Test void healthReportsUpWithDatabaseConnected() throws Exception {
        mvc.perform(get("/actuator/health")).andExpect(status().isOk()).andExpect(jsonPath("$.status").value("UP"));
    }
}
