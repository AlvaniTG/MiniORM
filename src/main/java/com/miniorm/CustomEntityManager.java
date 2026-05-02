package com.miniorm;

import java.sql.SQLException;

public interface CustomEntityManager {

    <T> void persist(T entity) throws SQLException;
    <T> T findById(Class<T> entityClass, Object primaryKey) throws SQLException;
    void beginTransaction() throws SQLException;
    void commit()  throws SQLException;
    void rollback() throws SQLException;
}
