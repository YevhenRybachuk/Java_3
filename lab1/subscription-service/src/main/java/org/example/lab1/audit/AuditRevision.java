package org.example.lab1.audit;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;
import org.hibernate.envers.RevisionNumber;
import org.hibernate.envers.RevisionEntity;
import org.hibernate.envers.RevisionTimestamp;

/** Ревізія Envers зберігає того самого автора, що й поля Spring Data auditing. */
@Getter
@Setter
@Entity
@Table(name = "REVINFO")
@RevisionEntity(AuditRevisionListener.class)
public class AuditRevision {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @RevisionNumber
    @Column(name = "REV")
    private int revisionNumber;

    @RevisionTimestamp
    @Column(name = "REVTSTMP")
    private long revisionTimestamp;

    @Column(name = "username", nullable = false, length = 255)
    private String username;
}
