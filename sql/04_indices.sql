-- Taller 9: índice candidato para el patrón categoría + activos en orden de id.
CREATE INDEX idx_producto_categoria_id_activo
ON demo_consultas.producto (categoria_id, id)
WHERE activo = true;

CREATE INDEX idx_venta_fecha ON demo_consultas.venta(fecha);
