package com.agrms.backend.service;

import com.agrms.backend.entity.AuditLogEntity;
import com.agrms.backend.entity.UserEntity;
import com.agrms.backend.repository.AuditLogRepository;
import org.springframework.stereotype.Service;

@Service
public class AuditService {

    private final AuditLogRepository auditLogRepository;

    public AuditService(AuditLogRepository auditLogRepository) {
        this.auditLogRepository = auditLogRepository;
    }

    public void record(UserEntity actor, String action, String entityType, String entityId, String detailsJson) {
        AuditLogEntity entry = new AuditLogEntity();
        entry.setActorUser(actor);
        entry.setAction(action);
        entry.setEntityType(entityType);
        entry.setEntityId(entityId);
        entry.setDetailsJson(detailsJson);
        auditLogRepository.save(entry);
    }
}
