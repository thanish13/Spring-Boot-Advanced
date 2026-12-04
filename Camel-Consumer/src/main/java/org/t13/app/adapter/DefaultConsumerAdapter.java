package org.t13.app.adapter;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.camel.Exchange;
import org.t13.app.config.RouteDefinition;
import org.t13.app.model.RouteResult;
import org.t13.app.processor.ProcessorResolver;
import org.t13.app.retry.RetryHandler;

import java.util.HashMap;
import java.util.Map;

@RequiredArgsConstructor
@Slf4j
public class DefaultConsumerAdapter implements ConsumerAdapter {
    private final ProcessorResolver processorResolver;
    private final RouteDefinition routeDefinition;
    private final RetryHandler retryHandler;

    @Override
    public String getRouteId() {
        return routeDefinition.getId();
    }

    @Override
    public void consume(Exchange exchange) {
        String routeId = getRouteId();
        log.info("Received message for route {}: {}", routeId, exchange.getMessage().getBody(String.class));
        String payload = exchange.getMessage().getBody(String.class);
        Map<String, Object> headers = new HashMap<>(exchange.getMessage().getHeaders());

        retryHandler.reset(exchange);

        log.info("Consuming message for route {}: payload={}, headers={}", routeId, payload, headers);

        try {
            RouteResult result = processorResolver.resolve(routeId).process(routeId, payload, headers);
            exchange.getMessage().setBody(result.payload());
            exchange.getMessage().setHeaders(result.headers());
        } catch (Exception e) {
            retryHandler.handleFailure(exchange, routeId, e);
            log.info("Processing failed for route {}. Error: {}", routeId, e.getMessage());
        }
    }
}
