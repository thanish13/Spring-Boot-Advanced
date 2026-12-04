package org.t13.app.processor;

import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.t13.app.model.RouteResult;

import java.util.Map;

@Component
@Slf4j
public class RouteAProcessor implements Processor {

    @Override
    public RouteResult process(String routeId, String payload, Map<String, Object> headers) throws Exception {
        // Implement your processing logic for Route A here
        // For example, you can modify the payload or headers as needed
        String modifiedPayload = "Processed by RouteAProcessor: " + payload;
        log.info("RouteAProcessor processing payload: {}", modifiedPayload);

        if(Math.random() < 1) { // Simulate a 50% chance of failure
            throw new Exception("Simulated processing error in RouteAProcessor");
        }

        return RouteResult.passThrough(modifiedPayload, headers);
    }
}
