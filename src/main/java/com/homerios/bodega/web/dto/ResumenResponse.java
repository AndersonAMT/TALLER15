package com.homerios.bodega.web.dto;

import java.util.List;

/** Agregados de los filtros actuales. Se consulta al cambiar filtros, no por página. */
public record ResumenResponse(
        int totalFiltrados,
        int totalActivos,
        int categoriasDistintas,
        String valorInventario,
        List<List<String>> categorias) {
}
