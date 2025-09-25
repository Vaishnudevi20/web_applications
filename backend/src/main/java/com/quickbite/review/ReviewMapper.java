package com.quickbite.review;

import com.quickbite.review.dto.ReviewDto;
import org.springframework.stereotype.Component;

@Component
public class ReviewMapper {
    public ReviewDto toDto(Review r) {
        return new ReviewDto(r.getId(), r.getProduct().getId(), r.getProduct().getName(), r.getRating(), r.getComment(), r.isApproved(), r.getHelpfulVotes(), r.getCreatedAt());
    }
}
