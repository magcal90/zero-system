package com.zero.notification.application.service.dispatch;

record WebhookPayload(String workflowId, String message, String recipient) {
}
