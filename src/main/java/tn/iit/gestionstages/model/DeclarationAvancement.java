package tn.iit.gestionstages.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.Instant;

@Entity
@Table(name = "declaration_avancement",
        indexes = {@Index(name = "idx_declaration_etape", columnList = "etape_id, id")})
public class DeclarationAvancement {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @NotBlank
    @Size(min = 1, max = 4000)
    @Column(name = "description", nullable = false, length = 4000)
    private String description;

    @NotNull
    @Column(name = "date_declaration", nullable = false)
    private Instant dateDeclaration;

    @NotNull
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "etape_id", nullable = false)
    private EtapeProgression etape;

    @NotNull
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "etudiant_id", nullable = false)
    private Etudiant etudiant;

    public DeclarationAvancement() {
    }

    public Long getId() {
        return id;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public Instant getDateDeclaration() {
        return dateDeclaration;
    }

    public void setDateDeclaration(Instant dateDeclaration) {
        this.dateDeclaration = dateDeclaration;
    }

    public EtapeProgression getEtape() {
        return etape;
    }

    public void setEtape(EtapeProgression etape) {
        this.etape = etape;
    }

    public Etudiant getEtudiant() {
        return etudiant;
    }

    public void setEtudiant(Etudiant etudiant) {
        this.etudiant = etudiant;
    }

}
