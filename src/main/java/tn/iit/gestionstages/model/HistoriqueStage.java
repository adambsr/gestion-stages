package tn.iit.gestionstages.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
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
import tn.iit.gestionstages.metier.enums.EtatStage;
import tn.iit.gestionstages.metier.enums.EvenementStage;

@Entity
@Table(name = "historique_stage",
        indexes = {@Index(name = "idx_historique_stage_date", columnList = "stage_id, date_evenement, id")})
public class HistoriqueStage {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @NotNull
    @Enumerated(EnumType.STRING)
    @Column(name = "evenement", nullable = false, length = 32)
    private EvenementStage evenement;

    @NotNull
    @Column(name = "date_evenement", nullable = false)
    private Instant dateEvenement;

    @NotBlank
    @Size(min = 1, max = 1000)
    @Column(name = "detail", nullable = false, length = 1000)
    private String detail;

    @Enumerated(EnumType.STRING)
    @Column(name = "ancien_etat", length = 32)
    private EtatStage ancienEtat;

    @Enumerated(EnumType.STRING)
    @Column(name = "nouvel_etat", length = 32)
    private EtatStage nouvelEtat;

    @NotNull
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "stage_id", nullable = false)
    private Stage stage;

    @NotNull
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "auteur_id", nullable = false)
    private Compte auteur;

    @ManyToOne(fetch = FetchType.LAZY, optional = true)
    @JoinColumn(name = "encadrant_affecte_id", nullable = true)
    private Enseignant encadrantAffecte;

    public HistoriqueStage() {
    }

    public Long getId() {
        return id;
    }

    public EvenementStage getEvenement() {
        return evenement;
    }

    public void setEvenement(EvenementStage evenement) {
        this.evenement = evenement;
    }

    public Instant getDateEvenement() {
        return dateEvenement;
    }

    public void setDateEvenement(Instant dateEvenement) {
        this.dateEvenement = dateEvenement;
    }

    public String getDetail() {
        return detail;
    }

    public void setDetail(String detail) {
        this.detail = detail;
    }

    public EtatStage getAncienEtat() {
        return ancienEtat;
    }

    public void setAncienEtat(EtatStage ancienEtat) {
        this.ancienEtat = ancienEtat;
    }

    public EtatStage getNouvelEtat() {
        return nouvelEtat;
    }

    public void setNouvelEtat(EtatStage nouvelEtat) {
        this.nouvelEtat = nouvelEtat;
    }

    public Stage getStage() {
        return stage;
    }

    public void setStage(Stage stage) {
        this.stage = stage;
    }

    public Compte getAuteur() {
        return auteur;
    }

    public void setAuteur(Compte auteur) {
        this.auteur = auteur;
    }

    public Enseignant getEncadrantAffecte() {
        return encadrantAffecte;
    }

    public void setEncadrantAffecte(Enseignant encadrantAffecte) {
        this.encadrantAffecte = encadrantAffecte;
    }

}
