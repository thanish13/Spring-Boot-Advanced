package org.t13.app.processor;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.Map;

@RequiredArgsConstructor
@Component
public class ProcessorResolver {

    private final Map<String, Processor> processorMap;

    public Processor resolve(String routeId) {

        Processor processor = processorMap.get(routeId + "Processor");

        if (processor == null) {
            throw new IllegalStateException("No processor registered for route: " + routeId);
        }
        return processor;
    }

}
