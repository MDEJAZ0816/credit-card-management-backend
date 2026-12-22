package com.application.ejaz.creditcard.notificationservice.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "notification_preferences", uniqueConstraints = @UniqueConstraint(columnNames = "owner"))
@Getter @NoArgsConstructor
public class NotificationPreference {
    @Id @Column(length = 36) private String id;
    @Column(nullable = false, length = 255) private String owner;
    @Column(name = "email_enabled", nullable = false) private boolean emailEnabled;
    @Column(name = "sms_enabled", nullable = false) private boolean smsEnabled;
    @Column(name = "updated_at", nullable = false) private Instant updatedAt;
    @Version private Long version;

    public NotificationPreference(String owner, boolean emailEnabled, boolean smsEnabled, Instant now) {
        id = UUID.randomUUID().toString();
        this.owner = owner;
        update(emailEnabled, smsEnabled, now);
    }

    public void update(boolean emailEnabled, boolean smsEnabled, Instant now) {
        this.emailEnabled = emailEnabled;
        this.smsEnabled = smsEnabled;
        updatedAt = now;
    }

    public boolean allows(Channel channel) {
        return switch (channel) {
            case IN_APP -> true;
            case EMAIL -> emailEnabled;
            case SMS -> smsEnabled;
        };
    }
}
