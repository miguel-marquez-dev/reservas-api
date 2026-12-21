-- Se ejecuta una sola vez al crear el contenedor de PostgreSQL.
-- La app usa un rol SIN superusuario: los superusuarios se saltan Row Level Security.
CREATE ROLE reservas_app LOGIN PASSWORD 'reservas' NOSUPERUSER NOBYPASSRLS;
CREATE DATABASE reservas OWNER reservas_app;
CREATE DATABASE reservas_test OWNER reservas_app;
