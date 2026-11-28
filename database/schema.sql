-- Entrada para psql. O backend aplica estas mesmas migrações via Flyway.
\set ON_ERROR_STOP on
BEGIN;
\ir ../backend-java/src/main/resources/db/migration/V1__carteira_e_usuarios.sql
\ir ../backend-java/src/main/resources/db/migration/V2__historico_de_importacoes.sql
COMMIT;
