package ma.youcode.affiliatelink.shared.observability;

import io.opentelemetry.api.OpenTelemetry;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThatCode;

class OpenTelemetryAppenderInstallerTest {

    @Test
    void afterPropertiesSet_installsTheAppenderWithoutError() {
        OpenTelemetryAppenderInstaller installer = new OpenTelemetryAppenderInstaller(OpenTelemetry.noop());

        assertThatCode(installer::afterPropertiesSet).doesNotThrowAnyException();
    }
}