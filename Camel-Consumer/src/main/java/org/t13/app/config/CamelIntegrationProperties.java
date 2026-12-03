package org.t13.app.config;

import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Configuration;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;

@ConfigurationProperties(prefix = "camel")
@Getter
@Setter
@Configuration
public class CamelIntegrationProperties {

    List<RouteDefinition> routes = new ArrayList<>();
}

