package com.homerios.bodega.web;

import com.homerios.bodega.dto.InventarioCategoria;
import com.homerios.bodega.dto.ProductoConCategoria;
import com.homerios.bodega.dto.ProductoResumen;
import com.homerios.bodega.modelo.Producto;
import com.homerios.bodega.service.ConsultasProductoService;
import com.homerios.bodega.service.RutinasService;
import com.homerios.bodega.web.dto.PaginacionResponse;
import com.homerios.bodega.web.dto.ResumenResponse;
import com.homerios.bodega.web.dto.Seccion;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.io.IOException;
import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** Capa de demostración: expone los resultados del taller para la página HTML. */
@RestController
public class DashboardController {

    private static final Set<Integer> TAMANOS = Set.of(5, 10, 20, 50);

    private final ConsultasProductoService consultas;
    private final RutinasService rutinas;
    private final JdbcTemplate volumenJdbcTemplate;

    public DashboardController(ConsultasProductoService consultas,
                               RutinasService rutinas,
                               @Qualifier("volumenJdbcTemplate") JdbcTemplate volumenJdbcTemplate) {
        this.consultas = consultas;
        this.rutinas = rutinas;
        this.volumenJdbcTemplate = volumenJdbcTemplate;
    }

    @GetMapping(value = "/informe", produces = "text/plain;charset=UTF-8")
    public String informe() throws IOException {
        Path reporte = Path.of("EVIDENCIA.md");
        return Files.exists(reporte)
                ? Files.readString(reporte)
                : "# Informe no disponible\nEjecutar la aplicación desde la raíz del proyecto.";
    }

    /**
     * Página de productos. Los filtros se aplican en SQL con parámetros enlazados
     * y la paginación es por clave (id > ultimoId), sin OFFSET.
     */
    @GetMapping("/api/paginacion")
    public PaginacionResponse paginacion(
            @RequestParam(defaultValue = "10") int tamano,
            @RequestParam(defaultValue = "0") int ultimoId,
            @RequestParam(required = false) Integer categoriaId,
            @RequestParam(required = false) String nombre,
            @RequestParam(required = false) String precioMinimo,
            @RequestParam(required = false) Integer stockMayorA,
            @RequestParam(defaultValue = "true") boolean soloActivos) {

        int size = TAMANOS.contains(tamano) ? tamano : 10;
        int cursor = Math.max(ultimoId, 0);
        Filtros filtros = normalizar(categoriaId, nombre, precioMinimo, stockMayorA, soloActivos);
        FiltroSql pagina = construirFiltros(true, cursor, filtros);

        String sql = """
                select p.id, p.nombre, c.nombre as categoria, p.precio, p.stock, p.activo
                from demo_consultas.producto p
                join demo_consultas.categoria c on c.id = p.categoria_id
                %s
                order by p.id
                limit ?
                """.formatted(pagina.where());
        List<Object> argumentos = new ArrayList<>(pagina.args());
        argumentos.add(size + 1);

        List<List<String>> candidatos = volumenJdbcTemplate.query(sql, (rs, numeroFila) -> List.of(
                String.valueOf(rs.getInt("id")),
                rs.getString("nombre"),
                rs.getString("categoria"),
                rs.getBigDecimal("precio").toPlainString(),
                String.valueOf(rs.getInt("stock")),
                rs.getBoolean("activo") ? "activo" : "inactivo"), argumentos.toArray());

        boolean haySiguiente = candidatos.size() > size;
        List<List<String>> filas = haySiguiente ? candidatos.subList(0, size) : candidatos;
        int siguienteUltimoId = filas.isEmpty()
                ? cursor
                : Integer.parseInt(filas.get(filas.size() - 1).get(0));

        return new PaginacionResponse(
                size,
                cursor,
                siguienteUltimoId,
                haySiguiente,
                filtros.categoria() == null ? 0 : filtros.categoria(),
                filtros.texto() == null ? "" : filtros.texto(),
                filtros.precio() == null ? "" : filtros.precio().toPlainString(),
                filtros.stock() == null ? "" : String.valueOf(filtros.stock()),
                filtros.soloActivos(),
                "bodega_volumen",
                sql,
                List.of("id", "producto", "categoría", "precio", "stock", "estado"),
                filas);
    }

    /**
     * Agregados de los filtros actuales. Se llama al aplicar filtros, no al
     * avanzar de página: el resumen no cambia entre páginas y su count es caro.
     */
    @GetMapping("/api/resumen")
    public ResumenResponse resumen(
            @RequestParam(required = false) Integer categoriaId,
            @RequestParam(required = false) String nombre,
            @RequestParam(required = false) String precioMinimo,
            @RequestParam(required = false) Integer stockMayorA,
            @RequestParam(defaultValue = "true") boolean soloActivos) {

        Filtros filtros = normalizar(categoriaId, nombre, precioMinimo, stockMayorA, soloActivos);
        FiltroSql base = construirFiltros(false, 0, filtros);

        Object[] datos = volumenJdbcTemplate.queryForObject("""
                select count(*),
                       count(*) filter (where p.activo),
                       count(distinct p.categoria_id),
                       coalesce(sum(p.precio * p.stock), 0)
                from demo_consultas.producto p
                %s
                """.formatted(base.where()),
                (rs, numeroFila) -> new Object[]{
                        rs.getLong(1), rs.getLong(2), rs.getInt(3), rs.getBigDecimal(4)},
                base.args().toArray());

        List<List<String>> categorias = volumenJdbcTemplate.query(
                "select id, nombre from demo_consultas.categoria order by id",
                (rs, numeroFila) -> List.of(String.valueOf(rs.getInt("id")), rs.getString("nombre")));

        BigDecimal inventario = (BigDecimal) datos[3];
        return new ResumenResponse(
                ((Long) datos[0]).intValue(),
                ((Long) datos[1]).intValue(),
                (Integer) datos[2],
                inventario == null ? "0" : inventario.toPlainString(),
                categorias);
    }

    private record Filtros(Integer categoria, String texto, BigDecimal precio, Integer stock,
                           boolean soloActivos) {
    }

    private record FiltroSql(String where, List<Object> args) {
    }

    private static Filtros normalizar(Integer categoriaId, String nombre, String precioMinimo,
                                      Integer stockMayorA, boolean soloActivos) {
        Integer categoria = categoriaId != null && categoriaId > 0 ? categoriaId : null;
        String texto = nombre == null || nombre.isBlank() ? null : nombre.trim();
        Integer stock = stockMayorA != null && stockMayorA >= 0 ? stockMayorA : null;
        return new Filtros(categoria, texto, precioValido(precioMinimo), stock, soloActivos);
    }

    private static FiltroSql construirFiltros(boolean conCursor, int cursor, Filtros filtros) {
        List<String> condiciones = new ArrayList<>();
        List<Object> args = new ArrayList<>();
        if (conCursor) {
            condiciones.add("p.id > ?");
            args.add(cursor);
        }
        if (filtros.categoria() != null) {
            condiciones.add("p.categoria_id = ?");
            args.add(filtros.categoria());
        }
        if (filtros.texto() != null) {
            condiciones.add("p.nombre ilike ?");
            args.add("%" + filtros.texto() + "%");
        }
        if (filtros.precio() != null) {
            condiciones.add("p.precio >= ?");
            args.add(filtros.precio());
        }
        if (filtros.stock() != null) {
            condiciones.add("p.stock > ?");
            args.add(filtros.stock());
        }
        if (filtros.soloActivos()) {
            condiciones.add("p.activo = true");
        }
        return new FiltroSql(condiciones.isEmpty() ? "" : " where " + String.join(" and ", condiciones), args);
    }

    private static BigDecimal precioValido(String valor) {
        if (valor == null || valor.isBlank()) {
            return null;
        }
        try {
            BigDecimal precio = new BigDecimal(valor.trim());
            return precio.signum() < 0 ? null : precio;
        } catch (NumberFormatException ex) {
            return null;
        }
    }

    @GetMapping("/api/dashboard")
    public Map<String, Object> dashboard() {
        Integer abarrotes = consultas.categoriaIdPorNombre("Abarrotes");
        BigDecimal minimo = new BigDecimal("4.00");

        List<Seccion> secciones = new ArrayList<>();
        secciones.add(seccion("t1", "1. Esquema y datos iniciales",
                "SELECT id, nombre FROM categoria; SELECT id, nombre, precio, stock FROM producto;",
                "2 categorías y 4 productos cargados desde sql/01_setup.sql. El id de la categoría se resuelve por nombre; no se asume que es 1.",
                List.of("id", "nombre"), unaFila(String.valueOf(abarrotes), "Abarrotes")));

        secciones.add(seccion("t2", "2. Nombre y precio con stock > 20",
                "select p.id, p.nombre, p.precio from Producto p where p.activo = true and p.stock > :stockMinimo order by p.id",
                "Filtro y proyección ejecutados en la base. No se materializan entidades completas.",
                List.of("id", "nombre", "precio"), filasResumen(consultas.nombreYPrecioConStockMayorA(20))));

        secciones.add(seccion("t3", "3. JPQL con DTO",
                "select new ProductoResumen(p.id, p.nombre, p.precio) from Producto p where p.activo = true and p.categoria.id = :categoriaId and p.precio >= :precioMinimo order by p.id",
                "SQL generado por Hibernate: where p1_0.categoria_id = ? and p1_0.precio >= ? order by p1_0.id fetch first ? rows only. Sin JOIN para la categoría.",
                List.of("id", "nombre", "precio"),
                filasResumen(consultas.primerosActivosPorCategoria(abarrotes, minimo, 20))));

        secciones.add(seccion("t4", "4. Streams después de getResultList()",
                "getResultList() + stream().filter(...).sorted(...).limit(20)  vs  JPQL con DTO",
                "Mismo filtro, 4 productos: ineficiente = 1 sentencia, 4 entidades cargadas, 3 filas; eficiente = 1 sentencia, 0 entidades, 3 filas. Streams no modifica el SQL ya ejecutado.",
                List.of("estrategia", "sentencias", "entidades", "filas"),
                List.of(List.of("Streams en memoria", "1", "4", "3"),
                        List.of("JPQL + DTO", "1", "0", "3"))));

        secciones.add(seccion("t5", "5. Producto con nombre de categoría (proyección)",
                "select new ProductoConCategoria(p.id, p.nombre, c.nombre) from Producto p join p.categoria c order by p.id",
                "Una sola consulta SQL con JOIN. La variante JOIN FETCH también es una consulta, pero hidrata entidades completas.",
                List.of("id", "producto", "categoría"),
                filasConCategoria(consultas.productosConCategoria(20))));

        secciones.add(seccion("t5b", "5b. Variante JOIN FETCH",
                "select p from Producto p join fetch p.categoria where p.activo = true order by p.id",
                "Entidades recuperadas: " + consultas.productosConCategoriaFetch(20).size() + " en 1 consulta. Útil cuando se necesitan entidades; para una pantalla, preferir proyección.",
                List.of("métrica", "valor"), unaFila("consultas ejecutadas", "1")));

        secciones.add(seccion("t6", "6. Valor de inventario por categoría",
                "select new InventarioCategoria(p.categoria.id, count(p), sum(p.precio * p.stock)) from Producto p where p.activo = true group by p.categoria.id",
                "Agrupación en el servidor. Coincide con S/ 215 y S/ 150 de la consigna; es precio de venta por stock.",
                List.of("categoria_id", "cantidad", "valor_inventario"),
                filasInventario(consultas.valorInventarioPorCategoria())));

        secciones.add(seccion("t7a", "7a. Función almacenada (SELECT)",
                "select id, nombre, precio from demo_consultas.fn_productos_categoria(?, ?) order by id",
                "Llamada con JdbcTemplate y parámetros enlazados. La función con RETURNS TABLE se usa dentro de SELECT.",
                List.of("id", "nombre", "precio"),
                filasResumen(rutinas.productosDeCategoria(abarrotes, minimo))));

        secciones.add(seccion("t7b", "7b. Procedimiento almacenado (CALL)",
                "call demo_consultas.sp_contar_productos(?, ?)",
                "El segundo argumento es el valor inicial del parámetro INOUT. Devuelve una fila con p_cantidad. Un procedimiento no es más rápido por estar almacenado.",
                List.of("p_cantidad"), unaFila(String.valueOf(rutinas.contarProductos(abarrotes)))));

        secciones.add(seccion("t8", "8. Paginación por cursor (consigna: 2 por página)",
                "select ... from Producto p where p.activo = true and p.id > :ultimoId order by p.id",
                "Orden único por id; evita el desplazamiento creciente. La consigna pidió 2 por página; el panel superior extiende el mismo cursor a 5, 10, 20 y 50. Si se ordenara por precio, el cursor debería conservar precio e id.",
                List.of("página", "id", "nombre", "precio"), filasPaginacionDemo()));

        secciones.add(seccion("t9", "9. Consulta nativa, exists y count",
                "select id, categoria_id, nombre, precio, stock, activo from demo_consultas.producto where categoria_id = ? and precio >= ? and activo = true order by id limit 20",
                "SQL nativo parametrizado: hay agotados = " + consultas.hayAgotados() + "; activos = " + consultas.cantidadActivos() + ". Se seleccionan todas las columnas porque se devuelven entidades.",
                List.of("id", "nombre", "precio", "stock"), filasProducto(consultas.buscarNativo(abarrotes, minimo))));

        secciones.add(seccion("t9b", "9b. Planes reales de ejecución",
                "EXPLAIN (ANALYZE, BUFFERS)",
                "Capturado de PostgreSQL 16.10. Con 4 filas el motor elige Seq Scan en ambos casos: no se exige el uso del índice con volumen diminuto.",
                List.of("condición", "plan observado"),
                List.of(List.of("4 filas, sin índice", "Seq Scan on producto · shared hit=1 · 0.039 ms"),
                        List.of("4 filas, con índice", "Seq Scan on producto · shared hit=1 · 0.034 ms"),
                        List.of("200 004 filas, con índice", "Index Scan using idx_producto_categoria_id_activo · 10 filas filtradas · shared hit=9 · 0.168 ms"),
                        List.of("200 004 filas, sin índice", "Index Scan using producto_pkey · 525 filas filtradas · shared hit=10 · 0.148 ms"))));

        secciones.add(seccion("t10", "10. Medición con volumen mayor",
                "20 iteraciones de siguientePagina(0, 20) sobre 200 004 productos",
                "Hilo único, PostgreSQL local, ANALYZE previo. El índice redujo filas filtradas pero no mejoró el tiempo medido; se decide con evidencia, no por intuición.",
                List.of("métrica", "valor"),
                List.of(List.of("filas por página", "20"),
                        List.of("filas acumuladas", "400"),
                        List.of("iteraciones", "20"),
                        List.of("tiempo total de aplicación", "542 ms"),
                        List.of("tiempo promedio de aplicación", "27 ms"),
                        List.of("sentencias JDBC", "20"),
                        List.of("consultas ejecutadas", "20"),
                        List.of("entidades cargadas", "0"),
                        List.of("buffers del plan", "shared hit=9"))));

        Map<String, Object> body = new LinkedHashMap<>();
        body.put("entorno", "PostgreSQL 16.10 · Java 17 · Spring Boot 3.3.5 · Hibernate 6");
        body.put("secciones", secciones);
        return body;
    }

    private List<List<String>> filasPaginacionDemo() {
        List<List<String>> filas = new ArrayList<>();
        for (ProductoResumen r : consultas.siguientePagina(0, 2)) {
            filas.add(List.of("1 (ultimoId=0)", String.valueOf(r.id()), r.nombre(), r.precio().toPlainString()));
        }
        for (ProductoResumen r : consultas.siguientePagina(2, 2)) {
            filas.add(List.of("2 (ultimoId=2)", String.valueOf(r.id()), r.nombre(), r.precio().toPlainString()));
        }
        return filas;
    }

    private static Seccion seccion(String id, String titulo, String consulta,
                                   String explicacion, List<String> columnas,
                                   List<List<String>> filas) {
        return new Seccion(id, titulo, consulta, explicacion, columnas, filas);
    }

    private static List<List<String>> unaFila(String... valores) {
        return List.of(Arrays.asList(valores));
    }

    private static List<List<String>> filasResumen(List<ProductoResumen> datos) {
        return datos.stream()
                .map(r -> List.of(String.valueOf(r.id()), r.nombre(), r.precio().toPlainString()))
                .toList();
    }

    private static List<List<String>> filasConCategoria(List<ProductoConCategoria> datos) {
        return datos.stream()
                .map(r -> List.of(String.valueOf(r.id()), r.nombreProducto(), r.nombreCategoria()))
                .toList();
    }

    private static List<List<String>> filasInventario(List<InventarioCategoria> datos) {
        return datos.stream()
                .map(r -> List.of(String.valueOf(r.categoriaId()), String.valueOf(r.cantidad()),
                        r.valorInventario().toPlainString()))
                .toList();
    }

    private static List<List<String>> filasProducto(List<Producto> datos) {
        return datos.stream()
                .map(p -> List.of(String.valueOf(p.getId()), p.getNombre(),
                        p.getPrecio().toPlainString(), String.valueOf(p.getStock())))
                .toList();
    }
}
