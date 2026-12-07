-- Schéma PostgreSQL 15+ / PostGIS 3 : circonscriptions législatives, députés et controverses sourcées.
CREATE EXTENSION IF NOT EXISTS postgis;

CREATE TABLE groupe_politique (
    sigle   VARCHAR(20)  PRIMARY KEY,
    nom     VARCHAR(200) NOT NULL,
    couleur CHAR(7)
);

CREATE TABLE depute (
    id         VARCHAR(20)  PRIMARY KEY,           -- identifiant Assemblée nationale (PAxxxx)
    civilite   VARCHAR(10)  NOT NULL,
    prenom     VARCHAR(100) NOT NULL,
    nom        VARCHAR(100) NOT NULL,
    groupe_sigle VARCHAR(20) REFERENCES groupe_politique (sigle)
);
CREATE INDEX idx_depute_groupe ON depute (groupe_sigle);

CREATE TABLE circonscription (
    code             VARCHAR(5)   PRIMARY KEY,     -- ex. 0104, 2A01, ZA01
    code_departement VARCHAR(3)   NOT NULL,
    nom_departement  VARCHAR(100) NOT NULL,
    nom              VARCHAR(100) NOT NULL,
    depute_id        VARCHAR(20)  UNIQUE REFERENCES depute (id),  -- NULL = siège sans député connu
    geom             geometry(Geometry, 4326) NOT NULL
);
CREATE INDEX idx_circonscription_geom ON circonscription USING GIST (geom);
CREATE INDEX idx_circonscription_departement ON circonscription (code_departement);

-- Cas documentés uniquement : chaque controverse doit avoir au moins une source (voir controverse_source).
CREATE TABLE controverse (
    id        BIGSERIAL PRIMARY KEY,
    depute_id VARCHAR(20)  NOT NULL REFERENCES depute (id) ON DELETE CASCADE,
    date_evenement VARCHAR(10) NOT NULL,           -- AAAA-MM-JJ ou AAAA quand la date exacte est incertaine
    type      VARCHAR(100) NOT NULL,
    statut    TEXT         NOT NULL,               -- distingue allégation de presse / condamnation, instance, recours
    resume    TEXT         NOT NULL,
    publiee   BOOLEAN      NOT NULL DEFAULT TRUE,  -- FALSE : proposée par la mise à jour automatique, à valider par un admin
    origine   VARCHAR(20)  NOT NULL DEFAULT 'manuelle'  -- 'manuelle' ou 'auto'
);
CREATE INDEX idx_controverse_depute ON controverse (depute_id);

-- Dernière recherche automatique de casseroles par député (ordre de traitement du job quotidien).
CREATE TABLE depute_verification (
    depute_id            VARCHAR(20)  PRIMARY KEY REFERENCES depute (id) ON DELETE CASCADE,
    derniere_verification TIMESTAMPTZ NOT NULL
);

CREATE TABLE controverse_source (
    controverse_id BIGINT NOT NULL REFERENCES controverse (id) ON DELETE CASCADE,
    url            TEXT   NOT NULL,
    PRIMARY KEY (controverse_id, url)
);
