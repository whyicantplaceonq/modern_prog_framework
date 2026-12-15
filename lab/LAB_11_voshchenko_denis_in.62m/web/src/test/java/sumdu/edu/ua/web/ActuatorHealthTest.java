package sumdu.edu.ua.web;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest(properties = "spring.datasource.url=jdbc:h2:mem:lab11-actuator;DB_CLOSE_DELAY=-1")
@AutoConfigureMockMvc
@ActiveProfiles("h2")
class ActuatorHealthTest {
    @Autowired MockMvc mvc;

    @Test void healthIsPublicAndHidesDetails() throws Exception {
        mvc.perform(get("/actuator/health")).andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("UP")).andExpect(jsonPath("$.components").doesNotExist());
    }

    @Test void metricsRedirectAnonymousUsersToLogin() throws Exception {
        mvc.perform(get("/actuator/metrics")).andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrlPattern("**/login"));
    }

    @Test @WithMockUser(roles = "USER") void metricsAreForbiddenForOrdinaryUsers() throws Exception {
        mvc.perform(get("/actuator/metrics")).andExpect(status().isForbidden());
    }

    @Test @WithMockUser(roles = "ADMIN") void metricsAreAvailableForAdministrator() throws Exception {
        mvc.perform(get("/actuator/metrics/jvm.memory.used")).andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("jvm.memory.used"));
    }
}
