package com.zero.common.application.observability;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.ConfigurationPropertiesSource;

@ConfigurationProperties(prefix = "zero.observability")
@ConfigurationPropertiesSource
public class ObservabilityProperties {

    /**
     * Default service tag applied to metrics when Spring application name is not present.
     */
    private String serviceName = "zero-service";

    public String getServiceName() {
        return serviceName;
    }

    public void setServiceName(String serviceName) {
        this.serviceName = serviceName;
    }
}
