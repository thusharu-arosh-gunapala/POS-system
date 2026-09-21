package com.smartpos.infrastructure.persistence;

import com.smartpos.config.AppProperties;
import com.smartpos.infrastructure.persistence.entity.ProductEntity;
import com.smartpos.infrastructure.persistence.entity.StockConversionEntity;
import com.smartpos.infrastructure.persistence.entity.StockMovementEntity;
import org.hibernate.SessionFactory;
import org.hibernate.cfg.Configuration;

public final class HibernateUtil {
    private static final SessionFactory SESSION_FACTORY = build();

    private HibernateUtil() {
    }

    public static SessionFactory sessionFactory() {
        return SESSION_FACTORY;
    }

    private static SessionFactory build() {
        Configuration cfg = new Configuration();
        cfg.setProperty("hibernate.connection.url", AppProperties.get("db.url"));
        cfg.setProperty("hibernate.connection.username", AppProperties.get("db.username"));
        cfg.setProperty("hibernate.connection.password", AppProperties.get("db.password"));
        cfg.setProperty("hibernate.connection.driver_class", "com.mysql.cj.jdbc.Driver");
        cfg.setProperty("hibernate.dialect", "org.hibernate.dialect.MySQLDialect");
        cfg.setProperty("hibernate.hbm2ddl.auto", "validate");
        cfg.setProperty("hibernate.show_sql", "false");

        cfg.addAnnotatedClass(ProductEntity.class);
        cfg.addAnnotatedClass(StockMovementEntity.class);
        cfg.addAnnotatedClass(StockConversionEntity.class);

        return cfg.buildSessionFactory();
    }
}
