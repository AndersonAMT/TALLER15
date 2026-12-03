-- Taller 9: plan baseline con los cuatro productos iniciales, antes del índice.
-- Con tan pocas filas el motor puede elegir Seq Scan: eso no prueba que falte un índice.
ANALYZE demo_consultas.producto;

\echo '=== EXPLAIN antes del índice (4 productos) ==='
EXPLAIN (ANALYZE, BUFFERS)
SELECT id, nombre, precio
FROM demo_consultas.producto
WHERE activo = true
AND categoria_id = 1
AND precio >= 4.00
ORDER BY id
LIMIT 20;
