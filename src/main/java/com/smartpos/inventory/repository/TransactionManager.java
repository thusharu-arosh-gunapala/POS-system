package com.smartpos.inventory.repository;

public interface TransactionManager {
    void inTransaction(Runnable action);
}
