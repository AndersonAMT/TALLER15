package com.homerios.bodega.dto;

import java.math.BigDecimal;

public record InventarioCategoria(Integer categoriaId, Long cantidad, BigDecimal valorInventario) {
}
