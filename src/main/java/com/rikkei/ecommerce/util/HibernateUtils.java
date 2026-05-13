package com.rikkei.ecommerce.util;

import org.hibernate.SessionFactory;
import org.hibernate.cfg.Configuration;

public final class HibernateUtils {
    private static final SessionFactory SESSION_FACTORY = new Configuration()
            .configure()
            .buildSessionFactory();

    private HibernateUtils() {
    }

    public static SessionFactory getSessionFactory() {
        return SESSION_FACTORY;
    }
}
