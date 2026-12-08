ALTER TABLE billets
    ADD COLUMN tarif VARCHAR(20) NOT NULL DEFAULT 'ADULTE',
    ADD COLUMN prix DECIMAL(6, 2) NOT NULL DEFAULT 0.00,
    ADD COLUMN public_uuid VARCHAR(36) NULL,
    ADD COLUMN statut VARCHAR(20) NOT NULL DEFAULT 'VALIDE';

UPDATE billets
SET prix = tarif_applique;

UPDATE billets
SET public_uuid = UUID()
WHERE public_uuid IS NULL;

ALTER TABLE billets
    MODIFY COLUMN public_uuid VARCHAR(36) NOT NULL,
    ADD UNIQUE KEY uq_billets_public_uuid (public_uuid),
    ADD CONSTRAINT chk_billets_type_tarif
        CHECK (tarif IN ('ADULTE', 'ENFANT', 'ETUDIANT', 'SENIOR')),
    ADD CONSTRAINT chk_billets_prix CHECK (prix >= 0),
    ADD CONSTRAINT chk_billets_statut
        CHECK (statut IN ('VALIDE', 'UTILISE', 'ANNULE'));

CREATE TABLE controles_billets (
    id INT AUTO_INCREMENT PRIMARY KEY,
    horodatage_utc DATETIME(6) NOT NULL,
    utilisateur_id INT NOT NULL,
    resultat VARCHAR(24) NOT NULL,
    jeton_extrait VARCHAR(80) NOT NULL,
    INDEX idx_controles_billets_horodatage (horodatage_utc),
    INDEX idx_controles_billets_utilisateur (utilisateur_id),
    CONSTRAINT chk_controles_billets_resultat CHECK (
        resultat IN ('VALIDE', 'DEJA_UTILISE', 'ANNULE', 'INCONNU', 'SIGNATURE_INVALIDE')
    ),
    CONSTRAINT fk_controles_billets_utilisateur
        FOREIGN KEY (utilisateur_id) REFERENCES utilisateurs(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
