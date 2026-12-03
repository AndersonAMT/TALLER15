package com.homerios.bodega.service;

import com.homerios.bodega.dto.InventarioCategoria;
import com.homerios.bodega.dto.ProductoConCategoria;
import com.homerios.bodega.dto.ProductoResumen;
import com.homerios.bodega.modelo.Categoria;
import com.homerios.bodega.modelo.Producto;
import com.homerios.bodega.repository.CategoriaRepository;
import com.homerios.bodega.repository.ProductoRepository;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import jakarta.persistence.criteria.CriteriaBuilder;
import jakarta.persistence.criteria.CriteriaQuery;
import jakarta.persistence.criteria.Predicate;
import jakarta.persistence.criteria.Root;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

@Service
@Transactional(readOnly = true)
public class ConsultasProductoService {

    @PersistenceContext
    private EntityManager em;

    private final ProductoRepository productoRepository;
    private final CategoriaRepository categoriaRepository;

    public ConsultasProductoService(ProductoRepository productoRepository,
                                    CategoriaRepository categoriaRepository) {
        this.productoRepository = productoRepository;
        this.categoriaRepository = categoriaRepository;
    }

    public Integer categoriaIdPorNombre(String nombre) {
        return categoriaRepository.findByNombre(nombre)
                .map(Categoria::getId)
                .orElseThrow(() -> new IllegalArgumentException("Categoría no encontrada: " + nombre));
    }

    /** Taller 2 y 3: solo nombre y precio, filtrando y proyectando en la base. */
    public List<ProductoResumen> nombreYPrecioConStockMayorA(int stockMinimo) {
        return em.createQuery("""
                        select new com.homerios.bodega.dto.ProductoResumen(p.id, p.nombre, p.precio)
                        from Producto p
                        where p.activo = true and p.stock > :stockMinimo
                        order by p.id
                        """, ProductoResumen.class)
                .setParameter("stockMinimo", stockMinimo)
                .getResultList();
    }

    /** Consulta general de la consigna: primeros N activos de una categoría con precio mínimo. */
    public List<ProductoResumen> primerosActivosPorCategoria(Integer categoriaId,
                                                             BigDecimal precioMinimo,
                                                             int limite) {
        validarLimite(limite);
        return em.createQuery("""
                        select new com.homerios.bodega.dto.ProductoResumen(p.id, p.nombre, p.precio)
                        from Producto p
                        where p.activo = true
                          and p.categoria.id = :categoriaId
                          and p.precio >= :precioMinimo
                        order by p.id
                        """, ProductoResumen.class)
                .setParameter("categoriaId", categoriaId)
                .setParameter("precioMinimo", precioMinimo)
                .setMaxResults(limite)
                .getResultList();
    }

    /** Mismo filtro que filtradoEnMemoria, pero resuelto por la base con proyección DTO. */
    public List<ProductoResumen> preciosFiltradosEnBase(BigDecimal precioMinimo) {
        return em.createQuery("""
                        select new com.homerios.bodega.dto.ProductoResumen(p.id, p.nombre, p.precio)
                        from Producto p
                        where p.activo = true and p.precio >= :precioMinimo
                        order by p.id
                        """, ProductoResumen.class)
                .setParameter("precioMinimo", precioMinimo)
                .setMaxResults(20)
                .getResultList();
    }

    /**
     * Demostración deliberada de lo que NO se debe hacer: carga la tabla completa
     * y aplica filtro, orden y límite en memoria con Streams.
     */
    @Deprecated(forRemoval = false)
    public List<Producto> filtradoEnMemoria(BigDecimal precioMinimo) {
        List<Producto> todos = em.createQuery("select p from Producto p", Producto.class).getResultList();
        return todos.stream()
                .filter(p -> p.isActivo() && p.getPrecio().compareTo(precioMinimo) >= 0)
                .sorted(Comparator.comparing(Producto::getId))
                .limit(20)
                .toList();
    }

    /** Taller 5: una sola consulta con proyección, sin navegar relaciones LAZY. */
    public List<ProductoConCategoria> productosConCategoria(int limite) {
        validarLimite(limite);
        return em.createQuery("""
                        select new com.homerios.bodega.dto.ProductoConCategoria(
                            p.id, p.nombre, c.nombre)
                        from Producto p join p.categoria c
                        order by p.id
                        """, ProductoConCategoria.class)
                .setMaxResults(limite)
                .getResultList();
    }

    /** Variante con entidad + relación: JOIN FETCH instead of una consulta por producto. */
    public List<Producto> productosConCategoriaFetch(int limite) {
        validarLimite(limite);
        return em.createQuery("""
                        select p from Producto p
                        join fetch p.categoria
                        where p.activo = true
                        order by p.id
                        """, Producto.class)
                .setMaxResults(limite)
                .getResultList();
    }

    /** Taller 6: agregación ejecutada en el servidor de base de datos. */
    public List<InventarioCategoria> valorInventarioPorCategoria() {
        return em.createQuery("""
                        select new com.homerios.bodega.dto.InventarioCategoria(
                            p.categoria.id, count(p), sum(p.precio * p.stock))
                        from Producto p
                        where p.activo = true
                        group by p.categoria.id
                        order by p.categoria.id
                        """, InventarioCategoria.class)
                .getResultList();
    }

    /** Criteria API: filtros dinámicos construidos como SQL, no sobre una lista cargada. */
    public List<ProductoResumen> buscarDinamico(Integer categoriaId,
                                                BigDecimal precioMinimo,
                                                int limite) {
        validarLimite(limite);
        CriteriaBuilder cb = em.getCriteriaBuilder();
        CriteriaQuery<ProductoResumen> cq = cb.createQuery(ProductoResumen.class);
        Root<Producto> p = cq.from(Producto.class);

        List<Predicate> filtros = new ArrayList<>();
        filtros.add(cb.isTrue(p.<Boolean>get("activo")));
        if (categoriaId != null) {
            filtros.add(cb.equal(p.get("categoria").get("id"), categoriaId));
        }
        if (precioMinimo != null) {
            filtros.add(cb.greaterThanOrEqualTo(p.<BigDecimal>get("precio"), precioMinimo));
        }

        cq.select(cb.construct(ProductoResumen.class,
                        p.get("id"), p.get("nombre"), p.get("precio")))
                .where(filtros.toArray(new Predicate[0]))
                .orderBy(cb.asc(p.get("id")));

        return em.createQuery(cq).setMaxResults(limite).getResultList();
    }

    /** Taller 8: paginación por clave (cursor), sin desplazamiento creciente. */
    public List<ProductoResumen> siguientePagina(int ultimoId, int tamano) {
        validarLimite(tamano);
        if (ultimoId < 0) {
            throw new IllegalArgumentException("El último id no puede ser negativo");
        }
        return em.createQuery("""
                        select new com.homerios.bodega.dto.ProductoResumen(p.id, p.nombre, p.precio)
                        from Producto p
                        where p.activo = true and p.id > :ultimoId
                        order by p.id
                        """, ProductoResumen.class)
                .setParameter("ultimoId", ultimoId)
                .setMaxResults(tamano)
                .getResultList();
    }

    /** Alternativa 7.1: paginación por desplazamiento; útil para saltar a páginas concretas. */
    public List<ProductoResumen> paginaPorDesplazamiento(int pagina, int tamano) {
        validarLimite(tamano);
        if (pagina < 1) {
            throw new IllegalArgumentException("La página empieza en 1");
        }
        int desplazamiento = Math.multiplyExact(pagina - 1, tamano);
        return em.createQuery("""
                        select new com.homerios.bodega.dto.ProductoResumen(p.id, p.nombre, p.precio)
                        from Producto p where p.activo = true order by p.id
                        """, ProductoResumen.class)
                .setFirstResult(desplazamiento)
                .setMaxResults(tamano)
                .getResultList();
    }

    public boolean hayAgotados() {
        return productoRepository.existsByActivoTrueAndStock(0);
    }

    public long cantidadActivos() {
        return productoRepository.countByActivoTrue();
    }

    public List<Producto> buscarNativo(Integer categoriaId, BigDecimal precioMinimo) {
        return productoRepository.buscarNativo(categoriaId, precioMinimo);
    }

    private static void validarLimite(int limite) {
        if (limite < 1 || limite > 100) {
            throw new IllegalArgumentException("Límite de página inválido: " + limite);
        }
    }
}
