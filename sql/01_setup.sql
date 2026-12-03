-- Esquema, tablas y datos iniciales del caso didáctico.
CREATE SCHEMA IF NOT EXISTS demo_consultas;

CREATE TABLE demo_consultas.categoria (
    id integer GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    nombre varchar(80) NOT NULL UNIQUE
);

CREATE TABLE demo_consultas.producto (
    id integer GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    categoria_id integer NOT NULL
        REFERENCES demo_consultas.categoria(id),
    nombre varchar(120) NOT NULL,
    precio numeric(10,2) NOT NULL CHECK (precio >= 0),
    stock integer NOT NULL CHECK (stock >= 0),
    activo boolean NOT NULL DEFAULT true
);

CREATE TABLE demo_consultas.venta (
    id integer GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    fecha timestamp without time zone NOT NULL,
    total numeric(12,2) NOT NULL CHECK (total >= 0)
);

INSERT INTO demo_consultas.categoria(nombre)
VALUES ('Abarrotes'), ('Bebidas');

INSERT INTO demo_consultas.producto
    (categoria_id, nombre, precio, stock)
SELECT c.id, d.nombre, d.precio, d.stock
FROM (VALUES
    ('Abarrotes', 'Arroz 1 kg', 4.50, 30),
    ('Abarrotes', 'Azúcar 1 kg', 4.00, 20),
    ('Bebidas', 'Agua 1 litro', 2.50, 40),
    ('Bebidas', 'Jugo de cocona', 5.00, 10)
) AS d(categoria, nombre, precio, stock)
JOIN demo_consultas.categoria c ON c.nombre = d.categoria;

INSERT INTO demo_consultas.venta(fecha, total) VALUES
('2026-11-01 09:00:00', 25.00),
('2026-11-01 15:00:00', 18.50),
('2026-11-02 10:00:00', 40.00);
