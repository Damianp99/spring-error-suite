package it.dlpm.springerrorobservability.autoconfigure;

import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import it.dlpm.springerrorobservability.service.ErrorObservationPublisher;
import org.junit.jupiter.api.Test;
import org.springframework.boot.autoconfigure.AutoConfigurations;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;

import static org.assertj.core.api.Assertions.assertThat;

class ErrorObservabilityAutoConfigurationTest {

    private final ApplicationContextRunner contextRunner = new ApplicationContextRunner()
            .withConfiguration(AutoConfigurations.of(ErrorObservabilityAutoConfiguration.class));

    @Test
    void doesNotFailWhenMeterRegistryIsMissing() {
        contextRunner.run(context -> {
            assertThat(context).hasNotFailed();
            assertThat(context).doesNotHaveBean(ErrorObservationPublisher.class);
        });
    }

    @Test
    void createsPublisherWhenMeterRegistryIsPresent() {
        contextRunner.withBean(MeterRegistry.class, SimpleMeterRegistry::new)
                .run(context -> assertThat(context).hasSingleBean(ErrorObservationPublisher.class));
    }

    @Test
    void backsOffWhenDisabled() {
        contextRunner
                .withBean(MeterRegistry.class, SimpleMeterRegistry::new)
                .withPropertyValues("error-observability.enabled=false")
                .run(context -> assertThat(context).doesNotHaveBean(ErrorObservationPublisher.class));
    }

    @Test
    void backsOffWhenPublisherBeanExists() {
        ErrorObservationPublisher custom = new ErrorObservationPublisher(
                new SimpleMeterRegistry(), new ErrorObservabilityProperties());
        contextRunner
                .withBean(MeterRegistry.class, SimpleMeterRegistry::new)
                .withBean(ErrorObservationPublisher.class, () -> custom)
                .run(context -> assertThat(context.getBean(ErrorObservationPublisher.class)).isSameAs(custom));
    }
}
