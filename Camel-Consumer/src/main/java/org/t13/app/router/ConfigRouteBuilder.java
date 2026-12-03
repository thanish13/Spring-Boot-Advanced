package org.t13.app.router;

import lombok.extern.slf4j.Slf4j;
import org.apache.camel.builder.RouteBuilder;
import org.springframework.stereotype.Component;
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
        properties.getRoutes().forEach(
                this::registerCamelRoute
        );
    }

    private void registerCamelRoute(RouteDefinition routeDefinition){
        ConsumerAdapter adapter = adapterRegistry.resolve(routeDefinition.getId());
        if (adapter == null) {
            throw new IllegalStateException("No consumer adapter registered for route: " + routeDefinition.getId());
        }
        log.info("Registering route with id: {} from: {} to: {}", routeDefinition.getId(), routeDefinition.getInbound(), routeDefinition.getOutbound());
        from(routeDefinition.getInbound())
                .id(routeDefinition.getId())
                .process(adapter::consume)
                .to(routeDefinition.getOutbound());
    }
}
