-- Taller 10: carga determinista en una base separada (bodega_volumen).
-- Ejecutar después de sql/01_setup.sql y sql/02_routines.sql en esa base.
INSERT INTO demo_consultas.categoria(nombre)
SELECT 'Categoría ' || lpad(i::text, 2, '0')
FROM generate_series(3, 20) AS g(i)
ON CONFLICT (nombre) DO NOTHING;

INSERT INTO demo_consultas.producto
    (categoria_id, nombre, precio, stock, activo)
SELECT ((i - 1) % 20) + 1,
       'Producto volumen ' || lpad(i::text, 6, '0'),
       (2 + (i % 700) / 100.0)::numeric(10,2),
       i % 60,
       (i % 10 <> 0)
FROM generate_series(1, 200000) AS g(i);

ANALYZE demo_consultas.producto;

SELECT count(*) AS productos_totales,
       count(*) FILTER (WHERE activo) AS activos
FROM demo_consultas.producto;
