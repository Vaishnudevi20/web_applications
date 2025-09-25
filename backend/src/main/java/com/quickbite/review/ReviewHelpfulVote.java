package com.quickbite.review;

import com.quickbite.user.User;
import jakarta.persistence.*;
import lombok.*;

@Entity
@Table(name = "review_helpful_votes", uniqueConstraints = @UniqueConstraint(columnNames = {"review_id","user_id"}))
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class ReviewHelpfulVote {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "review_id")
    private Review review;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id")
    private com.quickbite.user.User user;
}