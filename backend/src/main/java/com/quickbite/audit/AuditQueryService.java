package com.quickbite.audit;

import lombok.Data;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

@Service
public class AuditQueryService {

    private final MongoTemplate mongoTemplate;

    public AuditQueryService(MongoTemplate mongoTemplate) {
        this.mongoTemplate = mongoTemplate;
    }

    @Data
    public static class AuditLogView {
        private String id;
        private String actionType;
        private String entityType;
        private Long entityId;
        private Long actorUserId;
        private Instant createdAt;
        private Object before;
        private Object after;
    }

    public Page<AuditLogView> search(String entityType,
                                     Long entityId,
                                     AuditAction action,
                                     Instant from,
                                     Instant to,
                                     int page,
                                     int size) {
        List<Criteria> criteriaList = new ArrayList<>();
        if (entityType != null && !entityType.isBlank()) {
            criteriaList.add(Criteria.where("entityType").is(entityType));
        }
        if (entityId != null) {
            criteriaList.add(Criteria.where("entityId").is(entityId));
        }
        if (action != null) {
            criteriaList.add(Criteria.where("actionType").is(action.name()));
        }
        if (from != null) {
            criteriaList.add(Criteria.where("createdAt").gte(from));
        }
        if (to != null) {
            criteriaList.add(Criteria.where("createdAt").lte(to));
        }

        Criteria combined = criteriaList.isEmpty() ? new Criteria() : new Criteria().andOperator(criteriaList.toArray(new Criteria[0]));
        Query query = new Query(combined);
        long total = mongoTemplate.count(query, AuditLogDoc.class);
        Pageable pageable = PageRequest.of(page, size);
        query.with(pageable); // add pagination
        query.with(org.springframework.data.domain.Sort.by(org.springframework.data.domain.Sort.Direction.DESC, "createdAt"));
        List<AuditLogDoc> docs = mongoTemplate.find(query, AuditLogDoc.class);
        List<AuditLogView> views = docs.stream().map(this::toView).toList();
        return new PageImpl<>(views, pageable, total);
    }

    private AuditLogView toView(AuditLogDoc doc) {
        AuditLogView v = new AuditLogView();
        v.setId(doc.getId());
        v.setActionType(doc.getActionType());
        v.setEntityType(doc.getEntityType());
        v.setEntityId(doc.getEntityId());
        v.setActorUserId(doc.getActorUserId());
        v.setCreatedAt(doc.getCreatedAt());
        v.setBefore(doc.getBefore());
        v.setAfter(doc.getAfter());
        return v;
    }
}
