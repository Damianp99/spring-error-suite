package it.dlpm.springerrorobservability.autoconfigure;

import io.micrometer.core.instrument.MeterRegistry;
import io.opentelemetry.api.trace.Span;
import it.dlpm.springerrorobservability.service.ErrorObservationPublisher;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnClass;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;

/**
 * Auto-configuration for the error observability publisher.
 * <p>
 * The publisher is registered only when a {@link MeterRegistry} bean is present,
 * so applications without metrics infrastructure still start.
 * </p>
 */
@AutoConfiguration(afterName = {
        "org.springframework.boot.actuate.autoconfigure.metrics.MetricsAutoConfiguration",
        "org.springframework.boot.actuate.autoconfigure.metrics.CompositeMeterRegistryAutoConfiguration",
        "org.springframework.boot.actuate.autoconfigure.metrics.export.simple.SimpleMetricsExportAutoConfiguration"
})
@ConditionalOnClass({MeterRegistry.class, Span.class, ErrorObservationPublisher.class})
@ConditionalOnBean(MeterRegistry.class)
@ConditionalOnProperty(prefix = "error-observability", name = "enabled", havingValue = "true", matchIfMissing = true)
@EnableConfigurationProperties(ErrorObservabilityProperties.class)
public class ErrorObservabilityAutoConfiguration {

    /**
     * Creates a publisher bean if none exists.
     *
     * @param meterRegistry Micrometer registry
     * @param properties observability properties
     * @return publisher bean
     */
    @Bean
    @ConditionalOnMissingBean
    public ErrorObservationPublisher errorObservationPublisher(MeterRegistry meterRegistry,
                                                               ErrorObservabilityProperties properties) {
        return new ErrorObservationPublisher(meterRegistry, properties);
    }
}
