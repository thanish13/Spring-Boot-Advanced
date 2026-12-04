package org.t13.app.router;

import lombok.extern.slf4j.Slf4j;
import org.apache.camel.builder.RouteBuilder;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;
import org.t13.app.adapter.ConsumerAdapter;
import org.t13.app.adapter.ConsumerAdapterRegistry;
import org.t13.app.config.CamelIntegrationProperties;
import org.t13.app.config.RouteDefinition;
import org.t13.app.retry.RetryHandler;

@Slf4j
@Component
public class ConfigRouteBuilder extends RouteBuilder {

    private final CamelIntegrationProperties properties;
    private final ConsumerAdapterRegistry adapterRegistry;
    private final RetryHandler retryHandler;

    public ConfigRouteBuilder(CamelIntegrationProperties properties, ConsumerAdapterRegistry adapterRegistry, RetryHandler retryHandler) {
        this.properties = properties;
        this.adapterRegistry = adapterRegistry;
        this.retryHandler = retryHandler;
    }

    @Override
    public void configure() throws Exception {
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
        registerProcessingRoute(routeDefinition.getInbound(), routeDefinition.getId(), routeDefinition, adapter, retryHandler);
        registerProcessingRoute(routeDefinition.getRetryTopic(), routeDefinition.getId()+"-retry", routeDefinition, adapter, retryHandler);

        from(routeDefinition.getDeadLetterTopic())
                .id(routeDefinition.getId() + "-dead-letter")
                .log("Dead-letter message received for route " + routeDefinition.getId());
    }

    private void registerProcessingRoute(String inbound, String routeId, RouteDefinition routeDefinition, ConsumerAdapter adapter, RetryHandler retryHandler) {
        from(inbound)
                .id(routeId)
                .process(adapter::consume)
                .choice()
                    .when(retryHandler::shouldDeadLetter)
                        .to(routeDefinition.getDeadLetterTopic())
                        .log("Sending message to dead-letter topic for route " + routeId)
                    .when(retryHandler::shouldRetry)
                        .to(routeDefinition.getRetryTopic())
                        .log("Sending message to retry topic for route " + routeId)
                    .otherwise()
                        .to(routeDefinition.getOutbound())
                        .log("Message processed successfully for route " + routeId)
                .end();
    }
}
