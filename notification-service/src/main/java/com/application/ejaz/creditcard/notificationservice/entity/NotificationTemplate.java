package com.application.ejaz.creditcard.notificationservice.entity;

public enum NotificationTemplate {
    CARD_ISSUED("A simulated card update is available."),
    PAYMENT_STATUS_CHANGED("A simulated payment update is available."),
    STATEMENT_PUBLISHED("A simulated statement update is available."),
    REWARD_UPDATED("A simulated rewards update is available."),
    FRAUD_ALERT_RAISED("A simulated security alert is available.");

    private final String message;
    NotificationTemplate(String message) { this.message = message; }
    public String message() { return message; }
    public String version() { return "synthetic-v1"; }
}
