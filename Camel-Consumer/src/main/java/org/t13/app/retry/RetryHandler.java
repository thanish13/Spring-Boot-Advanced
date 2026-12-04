package org.t13.app.retry;

import lombok.extern.slf4j.Slf4j;
import org.apache.camel.Exchange;
import org.springframework.stereotype.Component;

@Component
@Slf4j
public class RetryHandler {

    public static final String RETRY_PROPERTY = "camel.retry.toRetry";
    public static final String DEAD_LETTER_PROPERTY = "camel.retry.toDeadLetter";

    private static final int MAX_RETRIES = 3;
    private static final String RETRY_COUNT_PROPERTY = "camel.retry.count";

    public void reset(Exchange exchange) {
        setRetryState(exchange, false, false);
    }

    public void handleFailure(Exchange exchange, String routeId, Exception exception) {
        String retryCountHeader = retryCountHeader(routeId);

        Object countObject = firstNonNull(
                exchange.getMessage().getHeader(retryCountHeader),
                exchange.getMessage().getHeader(RETRY_COUNT_PROPERTY),
                exchange.getProperty(retryCountHeader),
                exchange.getProperty(RETRY_COUNT_PROPERTY)
        );

        log.info("Handling failure for route {}. Headers: {}", routeId, exchange.getMessage().getHeaders());

        int retryCount = parseRetryCount(countObject, routeId);
        retryCount++;

        exchange.getMessage().setHeader(retryCountHeader, retryCount);
        exchange.getMessage().setHeader(RETRY_COUNT_PROPERTY, retryCount);
        exchange.setProperty(retryCountHeader, retryCount);
        exchange.setProperty(RETRY_COUNT_PROPERTY, retryCount);

        log.info("Updated retry count for route {}: {}", routeId, retryCount);

        boolean deadLetter = retryCount >= MAX_RETRIES;
        setRetryState(exchange, !deadLetter, deadLetter);
        exchange.setProperty(Exchange.EXCEPTION_CAUGHT, exception);
    }

    public boolean shouldRetry(Exchange exchange) {
        Boolean retry = exchange.getMessage().getHeader(RETRY_PROPERTY, Boolean.class);
        return Boolean.TRUE.equals(retry);
    }

    public boolean shouldDeadLetter(Exchange exchange) {
        Boolean deadLetter = exchange.getMessage().getHeader(DEAD_LETTER_PROPERTY, Boolean.class);
        return Boolean.TRUE.equals(deadLetter);
    }

    private void setRetryState(Exchange exchange, boolean retry, boolean deadLetter) {
        exchange.setProperty(RETRY_PROPERTY, retry);
        exchange.setProperty(DEAD_LETTER_PROPERTY, deadLetter);
        exchange.getMessage().setHeader(RETRY_PROPERTY, retry);
        exchange.getMessage().setHeader(DEAD_LETTER_PROPERTY, deadLetter);
    }

    public String retryCountHeader(String routeId) {
        return "camel.retry.count." + routeId;
    }

    private Object firstNonNull(Object... values) {
        for (Object value : values) {
            if (value != null) {
                return value;
            }
        }
        return null;
    }

    private int parseRetryCount(Object value, String routeId) {
        if (value == null) {
            return 0;
        }

        try {
            return Integer.parseInt(value.toString().trim());
        } catch (NumberFormatException e) {
            throw new IllegalStateException("Invalid retry count for route " + routeId + ": " + value, e);
        }
    }
}
