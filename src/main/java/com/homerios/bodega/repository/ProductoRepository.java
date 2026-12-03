package com.homerios.bodega.repository;

import com.homerios.bodega.modelo.Producto;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.math.BigDecimal;
import java.util.List;

public interface ProductoRepository extends JpaRepository<Producto, Integer> {

    boolean existsByActivoTrueAndStock(int stock);

    long countByActivoTrue();

    // Consulta nativa: tablas y columnas reales. Se seleccionan todas las columnas
    // mapeadas porque el resultado son entidades Producto.
    @Query(value = """
            select id, categoria_id, nombre, precio, stock, activo
            from demo_consultas.producto
            where categoria_id = :categoriaId
              and precio >= :precioMinimo
              and activo = true
            order by id
            limit 20
            """, nativeQuery = true)
    List<Producto> buscarNativo(@Param("categoriaId") Integer categoriaId,
                                @Param("precioMinimo") BigDecimal precioMinimo);
}
