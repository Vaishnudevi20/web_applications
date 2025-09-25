package com.quickbite.audit;

import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.aspectj.lang.reflect.MethodSignature;
import org.springframework.core.annotation.AnnotationUtils;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.stereotype.Component;
import lombok.extern.slf4j.Slf4j;
import com.quickbite.user.UserRepository;
import com.quickbite.category.CategoryRepository;
import com.quickbite.product.ProductRepository;

import java.lang.reflect.Method;
import java.util.Arrays;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * Lightweight AOP aspect placeholder for admin mutation capture.
 * NOTE: Security principal extraction & before-state loading will be improved later.
 */
@Aspect
@Component
@Slf4j
public class AuditAspect {

    private final AuditLogger auditLogger;
    private final UserRepository userRepository;
    private final CategoryRepository categoryRepository;
    private final ProductRepository productRepository;

    public AuditAspect(AuditLogger auditLogger,
                       UserRepository userRepository,
                       CategoryRepository categoryRepository,
                       ProductRepository productRepository) {
        this.auditLogger = auditLogger;
        this.userRepository = userRepository;
        this.categoryRepository = categoryRepository;
        this.productRepository = productRepository;
    }

    @Around("@annotation(com.quickbite.audit.TrackAudit)")
    public Object aroundAudited(ProceedingJoinPoint pjp) throws Throwable {
        Method method = ((MethodSignature) pjp.getSignature()).getMethod();
        TrackAudit annotation = AnnotationUtils.findAnnotation(method, TrackAudit.class);
        if (annotation == null) return pjp.proceed();

        Map<String, Object> argsByName = buildArgsMap(method, pjp.getArgs());
        Long entityId = null;
        Object idObj = argsByName.get(annotation.idParam());
        if (idObj instanceof Long l) entityId = l;
        else if (idObj instanceof Number n) entityId = n.longValue();
        Object beforeState = null; // captured only for update/delete
        if ((annotation.action() == AuditAction.UPDATE || annotation.action() == AuditAction.DELETE) && entityId != null) {
            beforeState = loadEntitySnapshot(annotation.entity(), entityId);
        }

        Object result = pjp.proceed();
        Object afterState = result; // for create/update typical service returns DTO/entity

        if (annotation.action() == AuditAction.CREATE && (annotation.idParam().isBlank() || entityId == null)) {
            entityId = extractId(result);
        }
        Long actorUserId = extractCurrentUserId();
        try {
            auditLogger.log(annotation.action(), annotation.entity(), entityId, beforeState, afterState, actorUserId);
        } catch (Exception e) {
            // Fail-safe: do not break business flow if audit logging fails.
            log.warn("Audit logging failed for action={} entity={} id={}: {}", annotation.action(), annotation.entity(), entityId, e.getMessage());
        }
        return result;
    }

    private Object loadEntitySnapshot(String entityType, Long id) {
        try {
            return switch (entityType) {
                case "Category" -> categoryRepository.findById(id).orElse(null);
                case "Product" -> productRepository.findById(id).orElse(null);
                case "Order" -> null; // Could be implemented later if needed
                case "Review" -> null; // Extend with repositories if snapshot required
                default -> null; // extend later for Order, Review, etc.
            };
        } catch (Exception e) {
            return null;
        }
    }

    private Long extractId(Object obj) {
        if (obj == null) return null;
        try {
            var cls = obj.getClass();
            try {
                var m = cls.getMethod("getId");
                Object v = m.invoke(obj);
                if (v instanceof Number n) return n.longValue();
            } catch (NoSuchMethodException ignored) {}
            try {
                var f = cls.getDeclaredField("id");
                f.setAccessible(true);
                Object v = f.get(obj);
                if (v instanceof Number n) return n.longValue();
            } catch (NoSuchFieldException ignored) {}
        } catch (Exception ignored) {}
        return null;
    }

    private Map<String, Object> buildArgsMap(Method method, Object[] args) {
        String[] names = Arrays.stream(method.getParameters()).map(p -> p.getName()).toArray(String[]::new);
        return Arrays.stream(names).collect(Collectors.toMap(n -> n, n -> {
            int idx = Arrays.asList(names).indexOf(n);
            return args[idx];
        }));
    }

    private Long extractCurrentUserId() {
        try {
            Authentication auth = SecurityContextHolder.getContext().getAuthentication();
            if (auth == null) return null;
            Object principal = auth.getPrincipal();
            String email = null;
            if (principal instanceof UserDetails ud) {
                email = ud.getUsername();
            } else if (principal instanceof String s) {
                // In some cases principal may just be the username string
                email = s;
            }
            if (email == null) return null;
            return userRepository.findByEmail(email).map(u -> u.getId()).orElse(null);
        } catch (Exception e) {
            return null;
        }
    }
}
