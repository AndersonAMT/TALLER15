-- Taller 11: índice para el filtro por texto de la interfaz.
-- Se ejecuta en bodega_volumen después de 01_carga.sql y 04_indices.sql.
--
-- Decisión por medición: el único candidato que mejoró el plan fue pg_trgm
-- sobre nombre. Un índice (stock, id) no fue elegido: con ORDER BY id LIMIT
-- el planificador prefiere producto_pkey y filtra sobre la marcha. Un índice
-- (id) WHERE activo tampoco mostró ganancia de tiempo y agrega costo de escritura.

DROP INDEX IF EXISTS demo_consultas.idx_producto_nombre_trgm;

\echo '=== ANTES: nombre ilike, sin índice ==='
EXPLAIN (ANALYZE, BUFFERS, TIMING OFF)
SELECT p.id, p.nombre, c.nombre AS categoria, p.precio, p.stock, p.activo
FROM demo_consultas.producto p
JOIN demo_consultas.categoria c ON c.id = p.categoria_id
WHERE p.id > 0 AND p.activo = false AND p.nombre ILIKE '%volumen 0000%'
ORDER BY p.id
LIMIT 11;

CREATE EXTENSION IF NOT EXISTS pg_trgm;
CREATE INDEX idx_producto_nombre_trgm
    ON demo_consultas.producto USING gin (nombre gin_trgm_ops);
ANALYZE demo_consultas.producto;

\echo '=== DESPUES: nombre ilike, con pg_trgm ==='
EXPLAIN (ANALYZE, BUFFERS, TIMING OFF)
SELECT p.id, p.nombre, c.nombre AS categoria, p.precio, p.stock, p.activo
FROM demo_consultas.producto p
JOIN demo_consultas.categoria c ON c.id = p.categoria_id
WHERE p.id > 0 AND p.activo = false AND p.nombre ILIKE '%volumen 0000%'
ORDER BY p.id
LIMIT 11;

\echo '=== stock > 20: plan elegido sin índice por stock ==='
EXPLAIN (ANALYZE, BUFFERS, TIMING OFF)
SELECT p.id, p.nombre, c.nombre AS categoria, p.precio, p.stock, p.activo
FROM demo_consultas.producto p
JOIN demo_consultas.categoria c ON c.id = p.categoria_id
WHERE p.id > 0 AND p.activo = true AND p.stock > 20
ORDER BY p.id
LIMIT 11;
