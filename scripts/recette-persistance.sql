-- Lecture seule sur la base fictive gestion_stages_demo.
SELECT id, email, role, actif, SHA2(mot_de_passe_hash, 256) AS empreinte FROM compte ORDER BY id;
SELECT * FROM etudiant ORDER BY id;
SELECT * FROM enseignant ORDER BY id;
SELECT * FROM entreprise ORDER BY id;
SELECT * FROM stage ORDER BY id;
SELECT * FROM etape_progression ORDER BY stage_id, ordre;
SELECT * FROM declaration_avancement ORDER BY id;
SELECT * FROM reunion_suivi ORDER BY id;
SELECT * FROM observation ORDER BY id;
SELECT * FROM livrable ORDER BY id;
SELECT * FROM historique_stage ORDER BY id;
SELECT COUNT(*) AS total, SUM(etat = 'PLANIFIE') AS planifies,
    SUM(etat = 'EN_COURS') AS en_cours, SUM(etat = 'TERMINE') AS termines,
    COUNT(enseignant_id) AS affectes, COUNT(*) - COUNT(enseignant_id) AS sans_encadrant
FROM stage;
