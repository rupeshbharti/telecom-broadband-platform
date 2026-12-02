package com.noidafibre.telecom.service;

import com.noidafibre.telecom.entity.AuditLog;
import com.noidafibre.telecom.repository.AuditLogRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class AuditService {

    private final AuditLogRepository auditLogRepository;

    @Transactional
    public void log(String entityType, Long entityId, String action, String actor, String detail) {
        AuditLog entry = AuditLog.builder()
                .entityType(entityType)
                .entityId(entityId)
                .action(action)
                .actor(actor != null ? actor : "system")
                .detail(detail)
                .build();
        auditLogRepository.save(entry);
    }
}
