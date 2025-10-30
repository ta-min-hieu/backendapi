package com.ringme.superapp.api.config;

import com.zaxxer.hikari.HikariDataSource;
import org.springframework.boot.autoconfigure.jdbc.DataSourceProperties;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Primary;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;

import javax.sql.DataSource;

@Configuration
//@EnableJpaRepositories(
//        basePackages = "com.ringme.encoder.repos.mysql",
//        entityManagerFactoryRef = "mysqlEntityManager",
//        transactionManagerRef = "mysqlTransactionManager"
//)
public class MultiDatabaseConfig {

    //superappcms
    @Primary
    @Bean(name = "superapp_cmsDataSourceProperties")
    @ConfigurationProperties("database.superapp-cms.datasource")
    public DataSourceProperties appDataSourceProperties() {
        return new DataSourceProperties();
    }

    //superappcms
    @Primary
    @Bean(name = "superapp_cmsDataSource")
    @ConfigurationProperties("database.superapp-cms.datasource.hikari")
    public DataSource superapp_cmsDataSource() {
        return appDataSourceProperties().initializeDataSourceBuilder().type(HikariDataSource.class).build();
    }

    @Primary
    @Bean(name = "superapp_cmsNamedParameterJdbcTemplate")
    public NamedParameterJdbcTemplate superapp_cmsNamedParameterJdbcTemplate() {
        return new NamedParameterJdbcTemplate(superapp_cmsDataSource());
    }

    @Bean(name = "superapp_cmsJdbcTemplate")
    public JdbcTemplate superapp_cmsJdbcTemplate() {
        return new JdbcTemplate(superapp_cmsDataSource());
    }

    //superapp
    @Primary
    @Bean(name = "superappDataSourceProperties")
    @ConfigurationProperties("database.superapp.datasource")
    public DataSourceProperties superappDataSourceProperties() {
        return new DataSourceProperties();
    }

    // superapp
    @Primary
    @Bean(name = "superappDataSource")
    @ConfigurationProperties("database.superapp.datasource.hikari")
    public DataSource superappDataSource() {
        return superappDataSourceProperties().initializeDataSourceBuilder().type(HikariDataSource.class).build();
    }

    @Bean(name = "superappJdbcTemplate")
    public JdbcTemplate superappJdbcTemplate() {
        return new JdbcTemplate(superappDataSource());
    }

    @Primary
    @Bean(name = "superappNamedJdbcTemplate")
    public NamedParameterJdbcTemplate superappNamedJdbcTemplate() {
        return new NamedParameterJdbcTemplate(superappDataSource());
    }

    // video
    @Primary
    @Bean(name = "videoDataSourceProperties")
    @ConfigurationProperties("database.video.datasource")
    public DataSourceProperties videoDataSourceProperties() {
        return new DataSourceProperties();
    }

    // video
    @Primary
    @Bean(name = "videoDataSource")
    @ConfigurationProperties("database.video.datasource.hikari")
    public DataSource videoDataSource() {
        return videoDataSourceProperties().initializeDataSourceBuilder().type(HikariDataSource.class).build();
    }

    @Primary
    @Bean(name = "videoNamedParameterJdbcTemplate")
    public NamedParameterJdbcTemplate videoNamedParameterJdbcTemplate() {
        return new NamedParameterJdbcTemplate(videoDataSource());
    }
}
