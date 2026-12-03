package com.homerios.bodega.evidencia;

import com.homerios.bodega.service.ConsultasProductoService;
import com.homerios.bodega.service.RutinasService;
import jakarta.persistence.EntityManagerFactory;
import org.hibernate.SessionFactory;
import org.hibernate.stat.Statistics;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.Collection;

/** Ejecuta las consultas del taller y deja salida capturable. Solo con el perfil "evidencia". */
@Component
@Profile("evidencia")
public class EvidenciaRunner implements ApplicationRunner {

    private final ConsultasProductoService consultas;
    private final RutinasService rutinas;
    private final EntityManagerFactory entityManagerFactory;

    public EvidenciaRunner(ConsultasProductoService consultas,
                           RutinasService rutinas,
                           EntityManagerFactory entityManagerFactory) {
        this.consultas = consultas;
        this.rutinas = rutinas;
        this.entityManagerFactory = entityManagerFactory;
    }

    @Override
    public void run(ApplicationArguments args) {
        System.out.println("=== INICIO EVIDENCIA ===");

        imprimir("T2 nombre y precio con stock > 20",
                consultas.nombreYPrecioConStockMayorA(20));

        Integer abarrotes = consultas.categoriaIdPorNombre("Abarrotes");
        imprimir("T3 primeros 20 activos de Abarrotes con precio >= 4.00",
                consultas.primerosActivosPorCategoria(abarrotes, new BigDecimal("4.00"), 20));

        imprimir("T5 producto con nombre de categoria (proyeccion)",
                consultas.productosConCategoria(20));

        imprimir("T5 variante JOIN FETCH (entidades)",
                consultas.productosConCategoriaFetch(20));

        imprimir("T6 valor de inventario por categoria",
                consultas.valorInventarioPorCategoria());

        imprimir("T7 funcion via JDBC",
                rutinas.productosDeCategoria(abarrotes, new BigDecimal("4.00")));
        System.out.println("T7 procedimiento via JDBC: "
                + rutinas.contarProductos(abarrotes));

        imprimir("T8 pagina 1 por cursor (ultimoId=0)", consultas.siguientePagina(0, 2));
        imprimir("T8 pagina 2 por cursor (ultimoId=2)", consultas.siguientePagina(2, 2));

        imprimir("T9 exists/count y consulta nativa",
                consultas.buscarNativo(abarrotes, new BigDecimal("4.00")));
        System.out.println("T9 hay agotados=" + consultas.hayAgotados()
                + ", activos=" + consultas.cantidadActivos());

        Statistics stats = entityManagerFactory.unwrap(SessionFactory.class).getStatistics();
        stats.clear();
        BigDecimal minimo = new BigDecimal("4.00");
        int inefficientRows = consultas.filtradoEnMemoria(minimo).size();
        System.out.println("T4 ineficiente (mismo filtro): sentencias=" + stats.getPrepareStatementCount()
                + ", entidades cargadas=" + stats.getEntityLoadCount()
                + ", filas devueltas=" + inefficientRows);

        stats.clear();
        int efficientRows = consultas.preciosFiltradosEnBase(minimo).size();
        System.out.println("T4 eficiente (mismo filtro): sentencias=" + stats.getPrepareStatementCount()
                + ", entidades cargadas=" + stats.getEntityLoadCount()
                + ", filas devueltas=" + efficientRows);

        System.out.println("=== FIN EVIDENCIA ===");
    }

    private static void imprimir(String titulo, Collection<?> filas) {
        System.out.println(titulo);
        filas.forEach(fila -> System.out.println("  " + fila));
        System.out.println("  filas=" + filas.size());
    }
}
