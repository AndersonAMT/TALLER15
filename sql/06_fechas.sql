-- Sección 10.2: no transformar la columna filtrada cuando existe un índice normal.
\echo '=== Conversión sobre la columna: el índice normal no sirve ==='
EXPLAIN (ANALYZE, BUFFERS)
SELECT id, fecha, total
FROM demo_consultas.venta
WHERE fecha::date = DATE '2026-11-01';

\echo '=== Intervalo semiabierto: la columna queda intacta ==='
EXPLAIN (ANALYZE, BUFFERS)
SELECT id, fecha, total
FROM demo_consultas.venta
WHERE fecha >= TIMESTAMP '2026-11-01 00:00:00'
AND fecha < TIMESTAMP '2026-11-02 00:00:00';
