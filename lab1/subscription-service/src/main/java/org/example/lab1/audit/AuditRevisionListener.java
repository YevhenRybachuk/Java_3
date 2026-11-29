package org.example.lab1.audit;

import org.hibernate.envers.RevisionListener;

/** Записує автора з контексту імпорту або автентифікованого Spring Security користувача. */
public class AuditRevisionListener implements RevisionListener {
    @Override
    public void newRevision(Object revisionEntity) {
        AuditRevision revision = (AuditRevision) revisionEntity;
        revision.setUsername(AuditActorContext.resolveActor());
    }
}
