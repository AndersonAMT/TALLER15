-- Taller 9: mismo plan luego de crear el índice.
ANALYZE demo_consultas.producto;

\echo '=== EXPLAIN después del índice (4 productos) ==='
EXPLAIN (ANALYZE, BUFFERS)
SELECT id, nombre, precio
FROM demo_consultas.producto
WHERE activo = true
AND categoria_id = 1
AND precio >= 4.00
ORDER BY id
LIMIT 20;
