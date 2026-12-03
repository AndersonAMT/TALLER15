-- SQL equivalente a las consultas Java del taller, para comparar resultados.

\echo '=== T2: nombre y precio de activos con stock > 20 ==='
SELECT id, nombre, precio
FROM demo_consultas.producto
WHERE activo = true AND stock > 20
ORDER BY id;

\echo '=== T5: producto con nombre de categoría ==='
SELECT p.id, p.nombre AS nombre_producto, c.nombre AS nombre_categoria
FROM demo_consultas.producto p
JOIN demo_consultas.categoria c ON c.id = p.categoria_id
ORDER BY p.id
LIMIT 20;

\echo '=== T6: valor de inventario por categoría ==='
SELECT p.categoria_id, count(*) AS cantidad,
       sum(p.precio * p.stock) AS valor_inventario
FROM demo_consultas.producto p
WHERE p.activo = true
GROUP BY p.categoria_id
ORDER BY p.categoria_id;

\echo '=== T7: función (SELECT) ==='
SELECT * FROM demo_consultas.fn_productos_categoria(1, 4.00) ORDER BY id;

\echo '=== T7: procedimiento (CALL) ==='
CALL demo_consultas.sp_contar_productos(1, 0::bigint);

\echo '=== T8: paginación por cursor, 2 por página ==='
SELECT id, nombre, precio FROM demo_consultas.producto
WHERE activo = true AND id > 0 ORDER BY id LIMIT 2;
SELECT id, nombre, precio FROM demo_consultas.producto
WHERE activo = true AND id > 2 ORDER BY id LIMIT 2;
