package org.t13.app.processor;

import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.t13.app.model.RouteResult;

import java.util.Map;

@Component
@Slf4j
public class RouteBProcessor implements Processor {

    @Override
    public RouteResult process(String routeId, String payload, Map<String, Object> headers) {
        String modifiedPayload = payload.replace("RouteAProcessor","RouteBProcessor");
        log.info("RouteBProcessor processing payload: {}", modifiedPayload);
        return RouteResult.passThrough(modifiedPayload, headers);
    }
}
