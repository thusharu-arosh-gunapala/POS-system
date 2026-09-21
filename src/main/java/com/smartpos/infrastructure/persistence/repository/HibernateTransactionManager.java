package com.smartpos.infrastructure.persistence.repository;

import com.smartpos.infrastructure.persistence.HibernateSessionContext;
import com.smartpos.infrastructure.persistence.HibernateUtil;
import com.smartpos.inventory.repository.TransactionManager;
import org.hibernate.Session;
import org.hibernate.Transaction;

public class HibernateTransactionManager implements TransactionManager {
    @Override
    public void inTransaction(Runnable action) {
        Session session = HibernateUtil.sessionFactory().openSession();
        Transaction tx = session.beginTransaction();
        try {
            HibernateSessionContext.bind(session);
            action.run();
            tx.commit();
        } catch (RuntimeException ex) {
            if (tx != null) {
                tx.rollback();
            }
            throw ex;
        } finally {
            HibernateSessionContext.clear();
            session.close();
        }
    }
}
