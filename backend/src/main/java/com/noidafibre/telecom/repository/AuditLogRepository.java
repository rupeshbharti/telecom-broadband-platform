package com.noidafibre.telecom.repository;

import com.noidafibre.telecom.entity.AuditLog;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AuditLogRepository extends JpaRepository<AuditLog, Long> {
}
