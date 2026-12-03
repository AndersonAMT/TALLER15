-- Taller 1: verificar categorías y productos cargados.
SELECT id, nombre FROM demo_consultas.categoria ORDER BY id;
SELECT id, categoria_id, nombre, precio, stock, activo
FROM demo_consultas.producto ORDER BY id;
SELECT count(*) AS total_productos FROM demo_consultas.producto;
