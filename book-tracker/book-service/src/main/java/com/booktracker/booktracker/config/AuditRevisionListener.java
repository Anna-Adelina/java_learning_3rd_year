package com.booktracker.booktracker.config;

import com.booktracker.booktracker.entity.AuditRevision;
import org.hibernate.envers.RevisionListener;

public class AuditRevisionListener implements RevisionListener {

    @Override
    public void newRevision(Object revisionEntity) {
        String username = new SecurityAuditorAware()
                .getCurrentAuditor()
                .orElse(SecurityAuditorAware.SYSTEM);
        ((AuditRevision) revisionEntity).setUsername(username);
    }
}