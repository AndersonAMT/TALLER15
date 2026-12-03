package com.homerios.bodega.service;

import com.homerios.bodega.dto.ProductoResumen;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.List;

@Service
public class RutinasService {

    private final JdbcTemplate jdbcTemplate;

    public RutinasService(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    /** Consulta tabular: una función con RETURNS TABLE se usa dentro de SELECT. */
    public List<ProductoResumen> productosDeCategoria(Integer categoriaId, BigDecimal precioMinimo) {
        return jdbcTemplate.query("""
                        select id, nombre, precio
                        from demo_consultas.fn_productos_categoria(?, ?)
                        order by id
                        """,
                (rs, numeroFila) -> new ProductoResumen(
                        rs.getInt("id"),
                        rs.getString("nombre"),
                        rs.getBigDecimal("precio")),
                categoriaId, precioMinimo);
    }

    /** Procedimiento con INOUT: se invoca con CALL y devuelve una fila. */
    public Long contarProductos(Integer categoriaId) {
        return jdbcTemplate.queryForObject(
                "call demo_consultas.sp_contar_productos(?, ?)",
                (rs, numeroFila) -> rs.getLong("p_cantidad"),
                categoriaId, 0L);
    }
}
