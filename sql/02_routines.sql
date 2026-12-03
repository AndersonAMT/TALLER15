-- Taller 7: rutinas almacenadas en PostgreSQL.
CREATE OR REPLACE FUNCTION demo_consultas.fn_productos_categoria(
    p_categoria_id integer,
    p_precio_minimo numeric
)
RETURNS TABLE(id integer, nombre varchar, precio numeric)
LANGUAGE sql
STABLE
AS $$
SELECT p.id, p.nombre, p.precio
FROM demo_consultas.producto p
WHERE p.activo = true
AND p.categoria_id = p_categoria_id
AND p.precio >= p_precio_minimo
ORDER BY p.id
LIMIT 20;
$$;

CREATE OR REPLACE PROCEDURE demo_consultas.sp_contar_productos(
    IN p_categoria_id integer,
    INOUT p_cantidad bigint
)
LANGUAGE plpgsql
AS $$
BEGIN
SELECT count(*) INTO p_cantidad
FROM demo_consultas.producto p
WHERE p.categoria_id = p_categoria_id
AND p.activo = true;
END;
$$;
