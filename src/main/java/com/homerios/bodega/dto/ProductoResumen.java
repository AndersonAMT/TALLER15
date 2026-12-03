package com.homerios.bodega.dto;

import java.math.BigDecimal;

public record ProductoResumen(Integer id, String nombre, BigDecimal precio) {
}
