package com.quickbite.audit;

import jakarta.persistence.*;
import lombok.*;
import java.time.Instant;

@Entity
@Table(name = "audit_logs", indexes = {
        @Index(name = "idx_audit_entity", columnList = "entityType,entityId"),
        @Index(name = "idx_audit_actor", columnList = "actorUserId")
})
@Getter @Setter
@Builder @NoArgsConstructor @AllArgsConstructor
public class AuditLog {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private Long actorUserId;

    @Column(length = 50)
    private String actionType; // CREATE / UPDATE / DELETE / STATUS_CHANGE / MODERATE

    @Column(length = 60)
    private String entityType; // Product, Category, Order, Review, User

    private Long entityId;

    @Lob
    private String beforeJson;

    @Lob
    private String afterJson;

    private Instant createdAt;

    @PrePersist
    void prePersist() { createdAt = Instant.now(); }
}
