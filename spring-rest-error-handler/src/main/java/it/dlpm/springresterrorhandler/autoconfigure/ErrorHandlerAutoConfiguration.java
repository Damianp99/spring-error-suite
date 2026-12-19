package it.dlpm.springresterrorhandler.autoconfigure;

import it.dlpm.springerrorcatalog.autoconfigure.ErrorCatalogAutoConfiguration;
import it.dlpm.springerrorcatalog.core.ErrorCatalog;
import it.dlpm.springerrorobservability.autoconfigure.ErrorObservabilityAutoConfiguration;
import it.dlpm.springerrorobservability.service.ErrorObservationPublisher;
import it.dlpm.springresterrorhandler.exception.RestExceptionHandler;
import it.dlpm.springresterrorhandler.exception.SecurityExceptionHandler;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.AutoConfigureAfter;
import org.springframework.boot.autoconfigure.condition.ConditionalOnBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnClass;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnWebApplication;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.MessageSource;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Autoconfiguration for the REST error handling library.
 * <p>
 * This configuration is active only in Servlet-based web applications and maps the {@link RestExceptionHandler}
 * to handle exceptions globally. It also enables configuration properties defined in {@link ErrorHandlerProperties}.
 * </p>
 */
@AutoConfiguration
@AutoConfigureAfter({ErrorCatalogAutoConfiguration.class, ErrorObservabilityAutoConfiguration.class})
@ConditionalOnWebApplication(type = ConditionalOnWebApplication.Type.SERVLET)
@ConditionalOnClass(RestExceptionHandler.class)
@ConditionalOnBean(ErrorCatalog.class)
@EnableConfigurationProperties(ErrorHandlerProperties.class)
public class ErrorHandlerAutoConfiguration {

    /**
     * Creates the auto-configuration instance.
     */
    public ErrorHandlerAutoConfiguration() {
    }

    /**
     * Creates a {@link RestExceptionHandler} bean if one is not already present.
     *
     * @param messageSource the message source for localization
     * @param properties    the configuration properties for error handling
     * @param catalog       shared error catalog
     * @param publisher     optional observability publisher
     * @return a new instance of {@link RestExceptionHandler}
     */
    @Bean
    @ConditionalOnMissingBean
    public RestExceptionHandler restExceptionHandler(MessageSource messageSource,
                                                     ErrorHandlerProperties properties,
                                                     ErrorCatalog catalog,
                                                     ObjectProvider<ErrorObservationPublisher> publisher) {
        return new RestExceptionHandler(messageSource, properties, catalog, publisher);
    }

    @Configuration(proxyBeanMethods = false)
    @ConditionalOnClass(name = {
            "org.springframework.security.core.AuthenticationException",
            "org.springframework.security.access.AccessDeniedException"
    })
    static class SecurityHandlerConfiguration {

        @Bean
        @ConditionalOnMissingBean
        public SecurityExceptionHandler securityExceptionHandler(ErrorHandlerProperties properties,
                                                                MessageSource messageSource,
                                                                ErrorCatalog catalog,
                                                                ObjectProvider<ErrorObservationPublisher> publisher) {
            return new SecurityExceptionHandler(properties, messageSource, catalog, publisher);
        }
    }
}
