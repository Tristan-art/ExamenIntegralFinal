-- Deja pedidosdb sin pedidos ni revisiones para repetir C1-C7 con datos conocidos.
-- Solo para la base local de laboratorio. Ejecutar con pedidos-service detenido o sin uso.
-- Después ejecutar inventario-service_ei/inventario-service/database/02_reset_stock_demo.sql para reiniciar el stock.
USE pedidosdb;
DELETE FROM pedido_revision;
DELETE FROM pedido_revision_precio;
DELETE FROM revision_pedido_legacy;
DELETE FROM pedido;
ALTER TABLE pedido AUTO_INCREMENT = 1;
ALTER TABLE pedido_revision AUTO_INCREMENT = 1;
