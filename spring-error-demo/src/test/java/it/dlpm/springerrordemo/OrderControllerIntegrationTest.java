package it.dlpm.springerrordemo;

import io.micrometer.core.instrument.MeterRegistry;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class OrderControllerIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private MeterRegistry meterRegistry;

    @Test
    void returnsExistingOrder() throws Exception {
        mockMvc.perform(get("/api/orders/ORD-100"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.orderId").value("ORD-100"))
                .andExpect(jsonPath("$.status").value("CONFIRMED"));
    }

    @Test
    void returnsProblemDetailAndRecordsMetricForNotFound() throws Exception {
        double before = countErrors("business.resource.not-found", "404");

        mockMvc.perform(get("/api/orders/ORD-404"))
                .andExpect(status().isNotFound())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.code").value("business.resource.not-found"))
                .andExpect(jsonPath("$.severity").value("MEDIUM"))
                .andExpect(jsonPath("$.retryable").value(false));

        assertThat(countErrors("business.resource.not-found", "404")).isEqualTo(before + 1.0);
    }

    @Test
    void returnsProblemDetailAndRecordsMetricForValidationFailure() throws Exception {
        double before = countErrors("validation.failed", "400");

        mockMvc.perform(post("/api/orders")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"orderId": "", "quantity": 0}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.code").value("validation.failed"))
                .andExpect(jsonPath("$.severity").value("LOW"));

        assertThat(countErrors("validation.failed", "400")).isEqualTo(before + 1.0);
    }

    @Test
    void returnsProblemDetailAndRecordsMetricForConflict() throws Exception {
        double before = countErrors("business.conflict", "409");

        mockMvc.perform(post("/api/orders")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"orderId": "ORD-100", "quantity": 3}
                                """))
                .andExpect(status().isConflict())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.status").value(409))
                .andExpect(jsonPath("$.code").value("business.conflict"))
                .andExpect(jsonPath("$.severity").value("MEDIUM"));

        assertThat(countErrors("business.conflict", "409")).isEqualTo(before + 1.0);
    }

    @Test
    void createsNewOrder() throws Exception {
        mockMvc.perform(post("/api/orders")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"orderId": "ORD-200", "quantity": 5}
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.orderId").value("ORD-200"))
                .andExpect(jsonPath("$.quantity").value(5))
                .andExpect(jsonPath("$.status").value("CREATED"));
    }

    @Test
    void returnsProblemDetailAndExposesActuatorMetricForUnexpectedError() throws Exception {
        double before = countErrors("system.illegal-state", "500");

        mockMvc.perform(get("/api/orders/boom"))
                .andExpect(status().isInternalServerError())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.status").value(500))
                .andExpect(jsonPath("$.code").value("system.illegal-state"))
                .andExpect(jsonPath("$.severity").value("HIGH"));

        assertThat(countErrors("system.illegal-state", "500")).isEqualTo(before + 1.0);

        mockMvc.perform(get("/actuator/metrics/app.errors.total"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("app.errors.total"))
                .andExpect(jsonPath("$.measurements[0].value").isNumber());
    }

    private double countErrors(String code, String status) {
        return meterRegistry.find("app.errors.total")
                .tag("error_code", code)
                .tag("http_status", status)
                .counters()
                .stream()
                .mapToDouble(counter -> counter.count())
                .sum();
    }
}
