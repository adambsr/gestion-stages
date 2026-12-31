package tn.iit.gestionstages.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.Table;

@Entity
@Table(name = "revocation_csr", indexes = @Index(name = "ix_revocation_csr_expiration", columnList = "expiration"))
public class RevocationCsr {
    @Id
    @Column(length = 36)
    private String id;

    @Column(nullable = false)
    private long expiration;

    protected RevocationCsr() {}
}
