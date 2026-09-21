package com.smartpos.infrastructure.persistence;

import org.hibernate.Session;

public final class HibernateSessionContext {
    private static final ThreadLocal<Session> CURRENT = new ThreadLocal<>();

    private HibernateSessionContext() {
    }

    public static void bind(Session session) {
        CURRENT.set(session);
    }

    public static Session currentSession() {
        Session session = CURRENT.get();
        if (session == null) {
            throw new IllegalStateException("No Hibernate session bound to current thread");
        }
        return session;
    }

    public static void clear() {
        CURRENT.remove();
    }
}
