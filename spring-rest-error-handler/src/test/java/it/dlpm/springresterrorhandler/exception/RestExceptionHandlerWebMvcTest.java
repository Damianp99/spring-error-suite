package it.dlpm.springresterrorhandler.exception;

import it.dlpm.springerrorcatalog.core.DefaultErrorCatalog;
import it.dlpm.springerrorcatalog.core.ErrorCatalog;
import it.dlpm.springresterrorhandler.autoconfigure.ErrorHandlerProperties;
import jakarta.persistence.EntityNotFoundException;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.MessageSource;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.context.support.StaticMessageSource;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.web.bind.annotation.*;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(controllers = RestExceptionHandlerWebMvcTest.TestController.class)
@AutoConfigureMockMvc(addFilters = false)
@Import({RestExceptionHandler.class, RestExceptionHandlerWebMvcTest.TestBeans.class})
class RestExceptionHandlerWebMvcTest {

    @Autowired
    private MockMvc mockMvc;

    @Nested
    @DisplayName("RFC 9457 payload contract")
    class Rfc9457Contract {

        @Test
        void entityNotFoundIsSerializedAsCanonical404ProblemDetail() throws Exception {
            mockMvc.perform(get("/test/entity-not-found"))
                    .andExpect(status().isNotFound())
                    .andExpect(jsonPath("$.status").value(404))
                    .andExpect(jsonPath("$.title").value("Resource not found"))
                    .andExpect(jsonPath("$.code").value("business.resource.not-found"))
                    .andExpect(jsonPath("$.type").value("business.resource.not-found"))
                    .andExpect(jsonPath("$.detail").value("Order not found"));
        }

        @Test
        void validationErrorContainsErrorsArrayAndFieldMetadata() throws Exception {
            mockMvc.perform(post("/test/validate")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("""
                                    {
                                      "name": ""
                                    }
                                    """))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.status").value(400))
                    .andExpect(jsonPath("$.code").value("validation.failed"))
                    .andExpect(jsonPath("$.errors[0].field").value("name"))
                    .andExpect(jsonPath("$.errors[0].object").value("request"));
        }
    }

    @RestController
    @RequestMapping("/test")
    static class TestController {

        @GetMapping("/entity-not-found")
        String entityNotFound() {
            throw new EntityNotFoundException("Order not found");
        }

        @PostMapping("/validate")
        String validate(@RequestBody @Valid Request request) {
            return request.name();
        }
    }

    record Request(@NotBlank String name) {
    }

    @TestConfiguration
    static class TestBeans {
        @Bean
        ErrorHandlerProperties errorHandlerProperties() {
            ErrorHandlerProperties properties = new ErrorHandlerProperties();
            properties.setMessageLocalization(false);
            return properties;
        }

        @Bean
        MessageSource messageSource() {
            return new StaticMessageSource();
        }

        @Bean
        ErrorCatalog errorCatalog() {
            return DefaultErrorCatalog.create();
        }
    }
}
