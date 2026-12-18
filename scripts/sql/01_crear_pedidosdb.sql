-- Crea la base y el usuario de laboratorio de pedidos-service (MySQL 8).
-- Las tablas las crea Flyway al arrancar pedidos-service (V1-V5).
-- Cambie la clave si no usa los valores por defecto de application.properties (variable DB_PASSWORD).
CREATE DATABASE IF NOT EXISTS pedidosdb CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci;
CREATE USER IF NOT EXISTS 'spedidos_app'@'localhost' IDENTIFIED BY 'userapp_2026!';
GRANT ALL PRIVILEGES ON pedidosdb.* TO 'spedidos_app'@'localhost';
FLUSH PRIVILEGES;
