package it.dlpm.springresterrorhandler.autoconfigure;

import it.dlpm.springerrorcatalog.autoconfigure.ErrorCatalogAutoConfiguration;
import it.dlpm.springresterrorhandler.exception.RestExceptionHandler;
import it.dlpm.springresterrorhandler.exception.SecurityExceptionHandler;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;
import org.springframework.boot.autoconfigure.AutoConfigurations;
import org.springframework.boot.test.context.FilteredClassLoader;
import org.springframework.boot.test.context.runner.WebApplicationContextRunner;
import org.springframework.context.MessageSource;
import org.springframework.context.support.StaticMessageSource;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Tests for {@link ErrorHandlerAutoConfiguration}.
 */
class ErrorHandlerAutoConfigurationTest {

    private final WebApplicationContextRunner contextRunner = new WebApplicationContextRunner()
            .withConfiguration(AutoConfigurations.of(
                    ErrorCatalogAutoConfiguration.class,
                    ErrorHandlerAutoConfiguration.class))
            .withBean(MessageSource.class, StaticMessageSource::new);

    @Test
    void createsRestExceptionHandlerByDefault() {
        contextRunner.run(context -> assertThat(context).hasSingleBean(RestExceptionHandler.class));
    }

    @Test
    void createsSecurityExceptionHandlerWhenSecurityIsPresent() {
        contextRunner.run(context -> assertThat(context).hasSingleBean(SecurityExceptionHandler.class));
    }

    @Test
    void doesNotCreateSecurityExceptionHandlerWhenSecurityIsMissing() {
        contextRunner
                .withClassLoader(new FilteredClassLoader(
                        "org.springframework.security.core",
                        "org.springframework.security.access"))
                .run(context -> assertThat(context).doesNotHaveBean(SecurityExceptionHandler.class));
    }

    @Test
    void backsOffWhenBeanPresent() {
        RestExceptionHandler custom = Mockito.mock(RestExceptionHandler.class);
        contextRunner.withBean(RestExceptionHandler.class, () -> custom)
                .run(context -> {
                    assertThat(context).hasSingleBean(RestExceptionHandler.class);
                    assertThat(context.getBean(RestExceptionHandler.class)).isSameAs(custom);
                });
    }

    @Test
    void backsOffWhenSecurityBeanPresent() {
        SecurityExceptionHandler custom = Mockito.mock(SecurityExceptionHandler.class);
        contextRunner.withBean(SecurityExceptionHandler.class, () -> custom)
                .run(context -> {
                    assertThat(context).hasSingleBean(SecurityExceptionHandler.class);
                    assertThat(context.getBean(SecurityExceptionHandler.class)).isSameAs(custom);
                });
    }
}
