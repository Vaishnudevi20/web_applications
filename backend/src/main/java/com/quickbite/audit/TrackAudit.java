package com.quickbite.audit;

import java.lang.annotation.*;

@Retention(RetentionPolicy.RUNTIME)
@Target({ElementType.METHOD})
@Documented
public @interface TrackAudit {
    AuditAction action();
    String entity(); // Product, Category, Order, Review, User
    String idParam() default "id"; // name of method param that holds entity id (if applicable)
}
