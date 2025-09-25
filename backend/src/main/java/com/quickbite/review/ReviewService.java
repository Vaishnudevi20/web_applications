package com.quickbite.review;

import com.quickbite.audit.AuditAction;
import com.quickbite.audit.TrackAudit;
import com.quickbite.common.NotFoundException;
import com.quickbite.product.Product;
import com.quickbite.product.ProductRepository;
import com.github.benmanes.caffeine.cache.Cache;
import com.github.benmanes.caffeine.cache.Caffeine;
import com.quickbite.review.dto.CreateReviewRequest;
import com.quickbite.review.dto.ReviewDto;
import com.quickbite.user.User;
import com.quickbite.user.UserRepository;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class ReviewService {

    private final ReviewRepository reviewRepository;
    private final ProductRepository productRepository;
    private final UserRepository userRepository;
    private final ReviewMapper mapper;
    private final ReviewHelpfulVoteRepository helpfulVoteRepository;
    private final Cache<Long, Double> averageRatingCache = Caffeine.newBuilder().maximumSize(1000).build();

    public ReviewService(ReviewRepository reviewRepository, ProductRepository productRepository, UserRepository userRepository, ReviewMapper mapper, ReviewHelpfulVoteRepository helpfulVoteRepository) {
        this.reviewRepository = reviewRepository;
        this.productRepository = productRepository;
        this.userRepository = userRepository;
        this.mapper = mapper;
        this.helpfulVoteRepository = helpfulVoteRepository;
    }

    @Transactional
    @TrackAudit(action = AuditAction.CREATE, entity = "Review")
    public ReviewDto create(CreateReviewRequest req) {
        User user = currentUser();
        if (reviewRepository.existsByUserIdAndProductId(user.getId(), req.productId())) {
            throw new IllegalArgumentException("You have already reviewed this product");
        }
        Product product = productRepository.findById(req.productId())
                .orElseThrow(() -> new NotFoundException("Product " + req.productId() + " not found"));
        Review r = Review.builder()
                .user(user)
                .product(product)
                .rating(req.rating())
                .comment(req.comment())
                .approved(false)
                .build();
        Review saved = reviewRepository.save(r);
        invalidateAverage(saved.getProduct().getId());
        return mapper.toDto(saved);
    }

    public List<ReviewDto> listForProduct(Long productId) {
        return reviewRepository.findAll().stream()
                .filter(r -> r.getProduct().getId().equals(productId) && r.isApproved())
                .map(mapper::toDto)
                .toList();
    }

    @Transactional
    @PreAuthorize("hasRole('ADMIN')")
    @TrackAudit(action = AuditAction.UPDATE, entity = "Review", idParam = "id")
    public ReviewDto approve(Long id) {
        Review r = reviewRepository.findById(id).orElseThrow(() -> new NotFoundException("Review " + id + " not found"));
        r.setApproved(true);
        invalidateAverage(r.getProduct().getId());
        return mapper.toDto(r);
    }

    @Transactional
    @TrackAudit(action = AuditAction.UPDATE, entity = "Review", idParam = "id")
    public ReviewDto markHelpful(Long id) {
        User user = currentUser();
        Review r = reviewRepository.findById(id).orElseThrow(() -> new NotFoundException("Review " + id + " not found"));
        if (!r.isApproved()) throw new IllegalArgumentException("Review not approved");
        if (helpfulVoteRepository.existsByReviewIdAndUserId(id, user.getId())) {
            return mapper.toDto(r); // idempotent
        }
        ReviewHelpfulVote vote = ReviewHelpfulVote.builder().review(r).user(user).build();
        helpfulVoteRepository.save(vote);
        r.setHelpfulVotes(r.getHelpfulVotes() + 1);
        return mapper.toDto(r);
    }

    public double averageRatingForProduct(Long productId) {
        Double cached = averageRatingCache.getIfPresent(productId);
        if (cached != null) return cached;
        double avg = reviewRepository.findAll().stream()
                .filter(r -> r.getProduct().getId().equals(productId) && r.isApproved())
                .mapToInt(Review::getRating)
                .average().orElse(0.0);
        averageRatingCache.put(productId, avg);
        return avg;
    }

    private void invalidateAverage(Long productId) { averageRatingCache.invalidate(productId); }

    private User currentUser() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null) throw new IllegalStateException("No auth");
        String email = auth.getName();
        return userRepository.findByEmail(email).orElseThrow(() -> new NotFoundException("User not found"));
    }
}
