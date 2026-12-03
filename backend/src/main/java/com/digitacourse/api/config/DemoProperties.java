package com.digitacourse.api.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

@Component
public class DemoProperties {

    private final boolean enabled;
    private final boolean allowInProduction;

    public DemoProperties(
            @Value("${app.demo.enabled:false}") boolean enabled,
            @Value("${app.demo.allow-in-production:false}") boolean allowInProduction) {
        this.enabled = enabled;
        this.allowInProduction = allowInProduction;
    }

    public boolean isEnabled() {
        return enabled;
    }

    public boolean isAllowInProduction() {
        return allowInProduction;
    }
}
