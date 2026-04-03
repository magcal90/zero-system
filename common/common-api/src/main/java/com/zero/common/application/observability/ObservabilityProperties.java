package com.zero.common.application.observability;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "zero.observability")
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
