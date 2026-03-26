package com.example.notification.entity;

import com.example.notification.enums.NotificationStatus;
import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;

@Entity
@Table(name = "notification_logs")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class NotificationLog {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "notification_id", nullable = false)
    private Notification notification;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private NotificationStatus status;

    @Column(name = "details", columnDefinition = "TEXT")
    private String details;

    @Column(name = "process_at", nullable = false)
    private LocalDateTime processAt;

    @PrePersist
    protected void onCreate() {
        if (processAt == null) {
            processAt = LocalDateTime.now();
        }
    }
}
