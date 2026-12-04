package org.t13.app.config;

import lombok.Getter;
import lombok.Setter;
import org.springframework.stereotype.Component;

@Getter
@Setter
@Component
public class RouteDefinition {

    String id;
    String inbound;
    String outbound;
    String retryTopic;
    String deadLetterTopic;
}
