package com.campus.service;

import com.campus.model.AuditLog;
import com.campus.repository.AuditRepository;
import com.campus.utility.CsvExporterUtil;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.io.File;
import java.io.IOException;
import java.util.List;

@Service
public class AuditService {

    private static final Logger log = LoggerFactory.getLogger(AuditService.class);

    private final AuditRepository auditRepository;

    public AuditService(AuditRepository auditRepository) {
        this.auditRepository = auditRepository;
    }

    public void recordAudit(String action, String entityType, String entityId,
                            Long userId, String username, String details) {
        AuditLog entry = new AuditLog(action, entityType, entityId, userId, username, details);
        try {
            auditRepository.save(entry);
            log.debug("Audit recorded: [{}] by user {} on {}/{}", action, username, entityType, entityId);
        } catch (Exception ex) {
            log.error("Failed to save audit record: {}", ex.getMessage(), ex);
        }
    }

    public List<AuditLog> getAllAuditLogs() {
        return auditRepository.findAll();
    }

    public File exportAuditLogsCsv(String filePath) throws IOException {
        List<AuditLog> list = auditRepository.findAll();
        return CsvExporterUtil.exportAuditLogsToCsv(list, filePath);
    }
}
