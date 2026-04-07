package com.zero.orchestrator.application.api.status;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.util.LinkedHashMap;
import java.util.Map;

@Component
@ConfigurationProperties(prefix = "status.portal")
public class StatusPortalProperties {

    private Map<String, String> targets = new LinkedHashMap<>();
    private String gateSummaryPath = "/tmp/mvp2-readiness-summary.json";
    private Duration connectTimeout = Duration.ofSeconds(2);
    private Duration readTimeout = Duration.ofSeconds(3);
    private boolean alertManagerEnabled = false;
    private String alertManagerApiUrl = "http://localhost:9093/api/v2/alerts";
    private String incidentHistoryDir = "/tmp";
    private String incidentHistoryGlob = "mvp2-readiness-summary*.json";
    private int incidentHistoryLimit = 20;

    public Map<String, String> getTargets() {
        return targets;
    }

    public void setTargets(Map<String, String> targets) {
        this.targets = targets;
    }

    public String getGateSummaryPath() {
        return gateSummaryPath;
    }

    public void setGateSummaryPath(String gateSummaryPath) {
        this.gateSummaryPath = gateSummaryPath;
    }

    public Duration getConnectTimeout() {
        return connectTimeout;
    }

    public void setConnectTimeout(Duration connectTimeout) {
        this.connectTimeout = connectTimeout;
    }

    public Duration getReadTimeout() {
        return readTimeout;
    }

    public void setReadTimeout(Duration readTimeout) {
        this.readTimeout = readTimeout;
    }

    public boolean isAlertManagerEnabled() {
        return alertManagerEnabled;
    }

    public void setAlertManagerEnabled(boolean alertManagerEnabled) {
        this.alertManagerEnabled = alertManagerEnabled;
    }

    public String getAlertManagerApiUrl() {
        return alertManagerApiUrl;
    }

    public void setAlertManagerApiUrl(String alertManagerApiUrl) {
        this.alertManagerApiUrl = alertManagerApiUrl;
    }

    public String getIncidentHistoryDir() {
        return incidentHistoryDir;
    }

    public void setIncidentHistoryDir(String incidentHistoryDir) {
        this.incidentHistoryDir = incidentHistoryDir;
    }

    public String getIncidentHistoryGlob() {
        return incidentHistoryGlob;
    }

    public void setIncidentHistoryGlob(String incidentHistoryGlob) {
        this.incidentHistoryGlob = incidentHistoryGlob;
    }

    public int getIncidentHistoryLimit() {
        return incidentHistoryLimit;
    }

    public void setIncidentHistoryLimit(int incidentHistoryLimit) {
        this.incidentHistoryLimit = incidentHistoryLimit;
    }
}
