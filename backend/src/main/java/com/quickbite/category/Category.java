package com.quickbite.category;

import jakarta.persistence.*;
import lombok.*;
import java.time.Instant;
    import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

@Entity
    @JsonIgnoreProperties({"hibernateLazyInitializer","handler"})
@Table(name = "categories")
@Getter @Setter
@Builder @NoArgsConstructor @AllArgsConstructor
public class Category {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 80)
    private String name;

    @Column(length = 255)
    private String description;

    private boolean active = true; // soft delete flag

    private Instant createdAt;
    private Instant updatedAt;

    @PrePersist
    void prePersist() {
        Instant now = Instant.now();
        createdAt = now;
        updatedAt = now;
    }

    @PreUpdate
    void preUpdate() { updatedAt = Instant.now(); }
}
