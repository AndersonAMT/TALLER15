package com.homerios.bodega.evidencia;

import com.homerios.bodega.service.ConsultasProductoService;
import jakarta.persistence.EntityManagerFactory;
import org.hibernate.SessionFactory;
import org.hibernate.stat.Statistics;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

/**
 * Taller 10: medición de aplicación sobre la base con 200 004 productos.
 * Se activa solo con el perfil "medicion-volumen".
 */
@Component
@Profile("medicion-volumen")
public class MedicionVolumenRunner implements ApplicationRunner {

    private static final int ITERACIONES = 20;
    private static final int TAMANO_PAGINA = 20;

    private final ConsultasProductoService consultas;
    private final EntityManagerFactory entityManagerFactory;

    public MedicionVolumenRunner(ConsultasProductoService consultas,
                                 EntityManagerFactory entityManagerFactory) {
        this.consultas = consultas;
        this.entityManagerFactory = entityManagerFactory;
    }

    @Override
    public void run(ApplicationArguments args) {
        Statistics stats = entityManagerFactory.unwrap(SessionFactory.class).getStatistics();
        stats.clear();

        long inicio = System.nanoTime();
        int filas = 0;
        for (int i = 0; i < ITERACIONES; i++) {
            filas += consultas.siguientePagina(0, TAMANO_PAGINA).size();
        }
        long totalNs = System.nanoTime() - inicio;

        System.out.println("=== MEDICION VOLUMEN ===");
        System.out.println("filas por pagina=" + TAMANO_PAGINA);
        System.out.println("filas acumuladas=" + filas);
        System.out.println("iteraciones=" + ITERACIONES);
        System.out.println("tiempo aplicacion total ms=" + totalNs / 1_000_000);
        System.out.println("tiempo aplicacion promedio ms=" + totalNs / 1_000_000 / ITERACIONES);
        System.out.println("sentencias preparadas=" + stats.getPrepareStatementCount());
        System.out.println("consultas ejecutadas=" + stats.getQueryExecutionCount());
        System.out.println("entidades cargadas=" + stats.getEntityLoadCount());
        System.out.println("=== FIN MEDICION ===");
    }
}
