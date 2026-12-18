CREATE TABLE IF NOT EXISTS pedido_revision (
    pedido_id BIGINT NOT NULL,
    numero_revision BIGINT NOT NULL,
    precio_unitario_anterior DECIMAL(12, 2) NOT NULL,
    precio_unitario_nuevo DECIMAL(12, 2) NOT NULL,
    total_anterior DECIMAL(12, 2) NOT NULL,
    total_nuevo DECIMAL(12, 2) NOT NULL,
    fecha TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (pedido_id, numero_revision)
);
