package com.homerios.bodega.web.dto;

import java.util.List;

/** Página actual de productos y filtros aplicados. El resumen vive en /api/resumen. */
public record PaginacionResponse(
        int tamano,
        int ultimoId,
        int siguienteUltimoId,
        boolean haySiguiente,
        int categoriaId,
        String nombre,
        String precioMinimo,
        String stockMayorA,
        boolean soloActivos,
        String fuente,
        String consulta,
        List<String> columnas,
        List<List<String>> filas) {
}
