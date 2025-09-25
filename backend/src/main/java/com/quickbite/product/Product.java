package com.quickbite.product;

import jakarta.persistence.*;
import lombok.*;
import java.math.BigDecimal;
import java.time.Instant;
    import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

@Entity
    @JsonIgnoreProperties({"hibernateLazyInitializer","handler"})
@Table(name = "products")
@Getter @Setter
@Builder @NoArgsConstructor @AllArgsConstructor
public class Product {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 120)
    private String name;

    @Column(length = 500)
    private String description;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "category_id")
    private com.quickbite.category.Category category;

    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal price;

    @Column(length = 255)
    private String imagePath; // relative path in uploads folder

    private boolean active = true; // soft delete flag

    @Column(nullable = false)
    private int stock = 0; // inventory quantity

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
