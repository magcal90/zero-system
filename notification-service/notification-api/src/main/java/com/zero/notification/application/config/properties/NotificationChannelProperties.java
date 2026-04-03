package com.zero.notification.application.config.properties;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "notification.channels")
public class NotificationChannelProperties {

    private final EmailProperties email = new EmailProperties();
    private final SmsProperties sms = new SmsProperties();
    private final WebhookProperties webhook = new WebhookProperties();

    public EmailProperties email() {
        return email;
    }

    public SmsProperties sms() {
        return sms;
    }

    public WebhookProperties webhook() {
        return webhook;
    }

    public static class EmailProperties {
        private String endpoint;
        private String from;
        private String defaultRecipient;

        public String getEndpoint() {
            return endpoint;
        }

        public void setEndpoint(String endpoint) {
            this.endpoint = endpoint;
        }

        public String getFrom() {
            return from;
        }

        public void setFrom(String from) {
            this.from = from;
        }

        public String getDefaultRecipient() {
            return defaultRecipient;
        }

        public void setDefaultRecipient(String defaultRecipient) {
            this.defaultRecipient = defaultRecipient;
        }
    }

    public static class SmsProperties {
        private String endpoint;
        private String defaultRecipient;

        public String getEndpoint() {
            return endpoint;
        }

        public void setEndpoint(String endpoint) {
            this.endpoint = endpoint;
        }

        public String getDefaultRecipient() {
            return defaultRecipient;
        }

        public void setDefaultRecipient(String defaultRecipient) {
            this.defaultRecipient = defaultRecipient;
        }
    }

    public static class WebhookProperties {
        private String endpoint;

        public String getEndpoint() {
            return endpoint;
        }

        public void setEndpoint(String endpoint) {
            this.endpoint = endpoint;
        }
    }
}
