package com.zero.orchestrator.application.api.raceportal;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

import java.time.Duration;

@Component
@ConfigurationProperties(prefix = "race.portal")
public class RacePortalProperties {

    private String eventInfoRaceUrlTemplate = "http://event-info-service:8080/api/v1/event-info/races/{raceId}";
    private String poolReconciliationUrlTemplate = "http://pool-service:8080/api/v1/pools/reconciliation/races/{raceId}";
    private String dividendOfficialUrlTemplate = "http://dividend-service:8080/api/v1/dividends/races/{raceId}";
    private Duration connectTimeout = Duration.ofSeconds(2);
    private Duration readTimeout = Duration.ofSeconds(3);

    public String getEventInfoRaceUrlTemplate() {
        return eventInfoRaceUrlTemplate;
    }

    public void setEventInfoRaceUrlTemplate(String eventInfoRaceUrlTemplate) {
        this.eventInfoRaceUrlTemplate = eventInfoRaceUrlTemplate;
    }

    public String getPoolReconciliationUrlTemplate() {
        return poolReconciliationUrlTemplate;
    }

    public void setPoolReconciliationUrlTemplate(String poolReconciliationUrlTemplate) {
        this.poolReconciliationUrlTemplate = poolReconciliationUrlTemplate;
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

    public String getDividendOfficialUrlTemplate() {
        return dividendOfficialUrlTemplate;
    }

    public void setDividendOfficialUrlTemplate(String dividendOfficialUrlTemplate) {
        this.dividendOfficialUrlTemplate = dividendOfficialUrlTemplate;
    }
}
