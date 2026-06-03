package com.zero.orchestrator.application.api.raceportal;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

import java.time.Duration;

@Component
@ConfigurationProperties(prefix = "race.portal")
public class RacePortalProperties {

    private String eventInfoRaceUrlTemplate = "http://event-info-service:8080/api/v1/event-info/races/{raceId}";
    private String eventInfoMeetingRacesUrlTemplate = "http://event-info-service:8080/api/v1/event-info/races?meetingId={meetingId}";
    private String poolReconciliationUrlTemplate = "http://pool-service:8080/api/v1/pools/reconciliation/races/{raceId}";
    private String dividendOfficialUrlTemplate = "http://settlement-service:8080/api/v1/dividends/races/{raceId}";
    private String statusPortalIndexUrl = "/internal/status-portal/index.html";
    private String readinessSummaryPath = "/tmp/mvp2-readiness-summary.json";
    private String runtimeSmokeEvidencePath = "/tmp/race-portal-runtime-smoke.json";
    private Duration cacheTtl = Duration.ofSeconds(10);
    private int cacheMaxEntries = 200;
    private Duration connectTimeout = Duration.ofSeconds(2);
    private Duration readTimeout = Duration.ofSeconds(3);

    public String getEventInfoRaceUrlTemplate() {
        return eventInfoRaceUrlTemplate;
    }

    public void setEventInfoRaceUrlTemplate(String eventInfoRaceUrlTemplate) {
        this.eventInfoRaceUrlTemplate = eventInfoRaceUrlTemplate;
    }

    public String getEventInfoMeetingRacesUrlTemplate() {
        return eventInfoMeetingRacesUrlTemplate;
    }

    public void setEventInfoMeetingRacesUrlTemplate(String eventInfoMeetingRacesUrlTemplate) {
        this.eventInfoMeetingRacesUrlTemplate = eventInfoMeetingRacesUrlTemplate;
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

    public String getStatusPortalIndexUrl() {
        return statusPortalIndexUrl;
    }

    public void setStatusPortalIndexUrl(String statusPortalIndexUrl) {
        this.statusPortalIndexUrl = statusPortalIndexUrl;
    }

    public String getReadinessSummaryPath() {
        return readinessSummaryPath;
    }

    public void setReadinessSummaryPath(String readinessSummaryPath) {
        this.readinessSummaryPath = readinessSummaryPath;
    }

    public String getRuntimeSmokeEvidencePath() {
        return runtimeSmokeEvidencePath;
    }

    public void setRuntimeSmokeEvidencePath(String runtimeSmokeEvidencePath) {
        this.runtimeSmokeEvidencePath = runtimeSmokeEvidencePath;
    }

    public Duration getCacheTtl() {
        return cacheTtl;
    }

    public void setCacheTtl(Duration cacheTtl) {
        this.cacheTtl = cacheTtl;
    }

    public int getCacheMaxEntries() {
        return cacheMaxEntries;
    }

    public void setCacheMaxEntries(int cacheMaxEntries) {
        this.cacheMaxEntries = cacheMaxEntries;
    }
}
