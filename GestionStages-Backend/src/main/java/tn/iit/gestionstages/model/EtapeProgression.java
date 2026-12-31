package tn.iit.gestionstages.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OneToOne;
import jakarta.persistence.OrderBy;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.Instant;
import java.util.List;
import java.util.ArrayList;
import tn.iit.gestionstages.metier.enums.EtatEtape;

@Entity
@Table(name = "etape_progression",
        uniqueConstraints = @UniqueConstraint(name = "uk_etape_stage_ordre", columnNames = {"stage_id", "ordre"}))
public class EtapeProgression {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Min(1)
    @Max(3)
    @Column(name = "ordre", nullable = false)
    private int ordre;

    @NotBlank
    @Size(min = 1, max = 100)
    @Column(name = "libelle", nullable = false, length = 100)
    private String libelle;

    @NotNull
    @Enumerated(EnumType.STRING)
    @Column(name = "etat", nullable = false, length = 32)
    private EtatEtape etat;

    @Column(name = "date_validation")
    private Instant dateValidation;

    @NotNull
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "stage_id", nullable = false)
    private Stage stage;

    @ManyToOne(fetch = FetchType.LAZY, optional = true)
    @JoinColumn(name = "validateur_id", nullable = true)
    private Enseignant validateur;

    @OneToOne(fetch = FetchType.LAZY, optional = true)
    @JoinColumn(name = "declaration_validee_id", nullable = true, unique = true)
    private DeclarationAvancement declarationValidee;

    @OneToMany(mappedBy = "etape")
    @OrderBy("id DESC")
    private List<DeclarationAvancement> declarations = new ArrayList<>();

    public EtapeProgression() {
    }

    public Long getId() {
        return id;
    }

    public int getOrdre() {
        return ordre;
    }

    public void setOrdre(int ordre) {
        this.ordre = ordre;
    }

    public String getLibelle() {
        return libelle;
    }

    public void setLibelle(String libelle) {
        this.libelle = libelle;
    }

    public EtatEtape getEtat() {
        return etat;
    }

    public void setEtat(EtatEtape etat) {
        this.etat = etat;
    }

    public Instant getDateValidation() {
        return dateValidation;
    }

    public void setDateValidation(Instant dateValidation) {
        this.dateValidation = dateValidation;
    }

    public Stage getStage() {
        return stage;
    }

    public void setStage(Stage stage) {
        this.stage = stage;
    }

    public Enseignant getValidateur() {
        return validateur;
    }

    public void setValidateur(Enseignant validateur) {
        this.validateur = validateur;
    }

    public DeclarationAvancement getDeclarationValidee() {
        return declarationValidee;
    }

    public void setDeclarationValidee(DeclarationAvancement declarationValidee) {
        this.declarationValidee = declarationValidee;
    }

    public List<DeclarationAvancement> getDeclarations() {
        return declarations;
    }

    public void ajouterDeclaration(DeclarationAvancement declaration) {
        declarations.add(declaration);
        declaration.setEtape(this);
    }
}
