package com.quickbite.audit;

import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.Data;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.Map;

@Document(collection = "audit_logs")
@Data
class AuditLogDoc {
    @Id
    private String id;
    private String actionType;
    private String entityType;
    private Long entityId;
    private Long actorUserId;
    private Map<String, Object> before;
    private Map<String, Object> after;
    private Instant createdAt;
}

interface AuditLogDocRepository extends org.springframework.data.mongodb.repository.MongoRepository<AuditLogDoc, String> { }

@Service
public class AuditLoggerImpl implements AuditLogger {

    private final AuditLogDocRepository repository;
    private final ObjectMapper objectMapper;

    public AuditLoggerImpl(AuditLogDocRepository repository, ObjectMapper objectMapper) {
        this.repository = repository;
        this.objectMapper = objectMapper;
    }

    @Override
    public void log(AuditAction action, String entityType, Long entityId, Object beforeState, Object afterState, Long actorUserId) {
        AuditLogDoc doc = new AuditLogDoc();
        doc.setActionType(action.name());
        doc.setEntityType(entityType);
        doc.setEntityId(entityId);
        doc.setActorUserId(actorUserId);
        doc.setBefore(convert(beforeState));
        doc.setAfter(convert(afterState));
        doc.setCreatedAt(Instant.now());
        repository.save(doc);
    }

    private Map<String,Object> convert(Object src) {
        if (src == null) return null;
        return objectMapper.convertValue(src, Map.class);
    }
}
