package com.quickbite.audit;

public interface AuditLogger {
    void log(AuditAction action, String entityType, Long entityId, Object beforeState, Object afterState, Long actorUserId);
}
