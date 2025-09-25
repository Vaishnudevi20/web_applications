package com.quickbite.review;

import org.springframework.data.jpa.repository.JpaRepository;

public interface ReviewHelpfulVoteRepository extends JpaRepository<ReviewHelpfulVote, Long> {
    boolean existsByReviewIdAndUserId(Long reviewId, Long userId);
}
