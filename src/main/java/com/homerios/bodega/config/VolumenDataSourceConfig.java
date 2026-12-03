package com.homerios.bodega.config;

import com.zaxxer.hikari.HikariConfig;
import com.zaxxer.hikari.HikariDataSource;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Primary;
import org.springframework.jdbc.core.JdbcTemplate;

import javax.sql.DataSource;

/**
 * Pool separado, usado solo por el panel de demostración de paginación.
 * No se registra como bean DataSource para no desplazar al DataSource principal de JPA.
 */
@Configuration
public class VolumenDataSourceConfig {

    /**
     * Al declarar otro JdbcTemplate, Boot retira su bean automático. Se declara
     * explícitamente el principal para que RutinasService siga usando bodega_demo.
     */
    @Bean
    @Primary
    public JdbcTemplate jdbcTemplate(DataSource dataSource) {
        return new JdbcTemplate(dataSource);
    }

    @Bean(name = "volumenJdbcTemplate")
    public JdbcTemplate volumenJdbcTemplate(
            @Value("${VOLUMEN_DB_URL:jdbc:postgresql://localhost:5432/bodega_volumen}") String url,
            @Value("${DB_USER:postgres}") String user,
            @Value("${DB_PASSWORD:}") String password) {
        HikariConfig config = new HikariConfig();
        config.setJdbcUrl(url);
        config.setUsername(user);
        config.setPassword(password);
        config.setPoolName("volumen-demo-pool");
        config.setMaximumPoolSize(4);
        return new JdbcTemplate(new HikariDataSource(config));
    }
}
