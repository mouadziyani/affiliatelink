package ma.youcode.affiliatelink.shared.observability;

import io.opentelemetry.api.OpenTelemetry;
import io.opentelemetry.instrumentation.logback.appender.v1_0.OpenTelemetryAppender;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.InitializingBean;
import org.springframework.stereotype.Component;

// Donne à l'appender Logback OTEL l'instance OpenTelemetry créée par Spring Boot.
// Sans ça, l'appender existe mais n'envoie rien.
@Component
@RequiredArgsConstructor
public class OpenTelemetryAppenderInstaller implements InitializingBean {

    private final OpenTelemetry openTelemetry;

    @Override
    public void afterPropertiesSet() {
        OpenTelemetryAppender.install(openTelemetry);
    }
}