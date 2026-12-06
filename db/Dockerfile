# PostGIS initialisé avec le schéma et les données au premier démarrage.
FROM postgis/postgis:16-3.4
ENV POSTGRES_DB=carte
COPY 001_schema.sql 002_data.sql /docker-entrypoint-initdb.d/
