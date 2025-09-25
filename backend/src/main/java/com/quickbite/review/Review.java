package com.quickbite.review;

import com.quickbite.product.Product;
import com.quickbite.user.User;
import jakarta.persistence.*;
import lombok.*;
import java.time.Instant;

@Entity
@Table(name = "reviews", uniqueConstraints = @UniqueConstraint(columnNames = {"user_id", "product_id"}))
@Getter @Setter
@Builder @NoArgsConstructor @AllArgsConstructor
public class Review {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id")
    private User user;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "product_id")
    private Product product;

    private int rating; // 1-5

    @Column(length = 500)
    private String comment;

    private boolean approved = false; // moderation flag

    private int helpfulVotes = 0; // number of helpful votes

    private Instant createdAt;

    @PrePersist
    void prePersist() { createdAt = Instant.now(); }
}
