package odk.malicompetences.backend.audit.repository;

import odk.malicompetences.backend.audit.entity.AuditLog;

import org.springframework.data.jpa.repository.JpaRepository;
import java.util.UUID;

public interface AuditLogRepository extends JpaRepository<AuditLog, UUID> {}
