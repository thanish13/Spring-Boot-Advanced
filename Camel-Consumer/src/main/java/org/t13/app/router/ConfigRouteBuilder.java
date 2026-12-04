package org.t13.app.router;

import lombok.extern.slf4j.Slf4j;
import org.apache.camel.Exchange;
import org.apache.camel.LoggingLevel;
import org.apache.camel.builder.RouteBuilder;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;
import org.t13.app.adapter.ConsumerAdapter;
import org.t13.app.adapter.ConsumerAdapterRegistry;
import org.t13.app.config.CamelIntegrationProperties;
import org.t13.app.config.RouteDefinition;

@Slf4j
@Component
public class ConfigRouteBuilder extends RouteBuilder {

    private final CamelIntegrationProperties properties;
    private final ConsumerAdapterRegistry adapterRegistry;

    public ConfigRouteBuilder(CamelIntegrationProperties properties, ConsumerAdapterRegistry adapterRegistry) {
        this.properties = properties;
        this.adapterRegistry = adapterRegistry;
    }

    @Override
    public void configure() throws Exception {
        onException(Exception.class)
                .maximumRedeliveries(3)
                .redeliveryDelay(1000)
                .backOffMultiplier(2.0)
                .useExponentialBackOff()
                .retryAttemptedLogLevel(LoggingLevel.WARN)
                .handled(true)
                .process(exchange -> {
                    Exception cause = exchange.getProperty(Exchange.EXCEPTION_CAUGHT, Exception.class);
                    if (cause != null) {
                        exchange.getMessage().setHeader("DLQ-Error-Message", cause.getMessage());
                        exchange.getMessage().setHeader("DLQ-Error-Class", cause.getClass().getName());
                    }
                })
                .toD("${exchangeProperty.camelDeadLetterTopic}")
                .log("Message sent to the dead-letter topic");

        properties.getRoutes().forEach(
                this::registerCamelRoute
        );
    }

    private void registerCamelRoute(RouteDefinition routeDefinition) {
        ConsumerAdapter adapter = adapterRegistry.resolve(routeDefinition.getId());
        if (adapter == null) {
            throw new IllegalStateException("No consumer adapter registered for route: " + routeDefinition.getId());
        }
        if (!StringUtils.hasText(routeDefinition.getRetryTopic())
                || !StringUtils.hasText(routeDefinition.getDeadLetterTopic())) {
            throw new IllegalStateException("Retry and dead-letter topics must be configured for route: " + routeDefinition.getId());
        }

        log.info("Registering route with id: {} from: {} to: {}", routeDefinition.getId(), routeDefinition.getInbound(), routeDefinition.getOutbound());
        registerProcessingRoute(routeDefinition.getInbound(), routeDefinition.getId(), routeDefinition, adapter);
        registerProcessingRoute(routeDefinition.getRetryTopic(), routeDefinition.getId() + "-retry", routeDefinition, adapter);

        from(routeDefinition.getDeadLetterTopic())
                .id(routeDefinition.getId() + "-dead-letter")
                .log("Dead-letter message received for route " + routeDefinition.getId());
    }

    private void registerProcessingRoute(String inbound, String routeId, RouteDefinition routeDefinition, ConsumerAdapter adapter) {

        from(inbound)
                .routeId(routeId)
                .process(exchange -> {
                    exchange.setProperty("camelDeadLetterTopic", routeDefinition.getDeadLetterTopic());
                    exchange.setProperty("camelRouteId", routeId);
                })
                .process(adapter::consume)
                .to(routeDefinition.getOutbound())
                .log("Message processed successfully for route " + routeId);
    }

}
