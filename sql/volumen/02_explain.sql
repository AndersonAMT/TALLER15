-- Taller 9 y 10: planes sobre 200 004 productos, con y sin el índice.
-- La consulta es idéntica; solo cambia la disponibilidad del índice.

\echo '=== CON índice (200 004 filas) ==='
EXPLAIN (ANALYZE, BUFFERS)
SELECT id, nombre, precio
FROM demo_consultas.producto
WHERE activo = true
AND categoria_id = 1
AND precio >= 4.00
ORDER BY id
LIMIT 20;

DROP INDEX IF EXISTS demo_consultas.idx_producto_categoria_id_activo;

\echo '=== SIN índice (200 004 filas) ==='
EXPLAIN (ANALYZE, BUFFERS)
SELECT id, nombre, precio
FROM demo_consultas.producto
WHERE activo = true
AND categoria_id = 1
AND precio >= 4.00
ORDER BY id
LIMIT 20;

CREATE INDEX idx_producto_categoria_id_activo
ON demo_consultas.producto (categoria_id, id)
WHERE activo = true;
