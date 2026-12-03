package com.homerios.bodega.web.dto;

import java.util.List;

public record Seccion(String id,
                      String titulo,
                      String consulta,
                      String explicacion,
                      List<String> columnas,
                      List<List<String>> filas) {
}
