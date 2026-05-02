package com.miniorm;

import java.lang.reflect.Field;
import java.lang.reflect.InvocationTargetException;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

public class MyCustomEntityManager implements CustomEntityManager {

    private final ConnectionPool connectionPool;

    private Connection currentConnection;

    public MyCustomEntityManager(ConnectionPool connectionPool) {
        this.connectionPool = connectionPool;
    }

    @Override
    public <T> void persist(T entity) throws SQLException {
        if (currentConnection == null) {
            throw new SQLException("Transaction not started");
        }
        Class<?> entityClass = entity.getClass();
        MyTable myTable = entityClass.getAnnotation(MyTable.class);
        if (myTable == null) {
            throw new SQLException("Entity " + entityClass.getName() + " does not have @MyTable annotation");
        }
        Field[] fields = entityClass.getDeclaredFields();
        int count = 0;
        StringBuilder sb = new StringBuilder();
        sb.append("INSERT INTO ").append(myTable.tableName()).append(" (");
        for (Field field : fields) {
            if (field.isAnnotationPresent(MyColumn.class)) {
                MyColumn column = field.getAnnotation(MyColumn.class);
                sb.append(column.columnName()).append(",");
                count++;
            }
        }
        if (count == 0) {
            throw new SQLException("Entity " + entityClass.getName() + " does not have any @MyColumn annotations");
        }
        sb.deleteCharAt(sb.length() - 1);
        sb.append(") VALUES (");
        for (int i = 0; i < count; i++) {
            sb.append("?,");
        }
        sb.deleteCharAt(sb.length() - 1);
        sb.append(");");
        try (PreparedStatement statement = currentConnection.prepareStatement(sb.toString())) {
            count = 0;
            for (Field field : fields) {
                field.setAccessible(true);
                if (field.isAnnotationPresent(MyColumn.class)) {
                    try {
                        statement.setObject(++count, field.get(entity));
                    } catch (IllegalAccessException e) {
                        throw new RuntimeException(e);
                    }
                }

            }
            statement.execute();
        } catch (SQLException e) {
            throw new SQLException(e);
        }
    }

    @Override
    public <T> T findById(Class<T> entityClass, Object primaryKey) throws SQLException {
        if (currentConnection == null) {
            throw new SQLException("Transaction not started");
        }
        MyTable myTable = entityClass.getAnnotation(MyTable.class);
        Field idField = getField(entityClass, myTable);
        MyColumn idFieldColumn = idField.getAnnotation(MyColumn.class);
        if (idFieldColumn == null) {
            throw new SQLException("Entity " + entityClass.getName() + " does not have @MyColumn annotation on ID field");
        }
        String sql = "SELECT * FROM " +
                myTable.tableName() +
                " WHERE " +
                idFieldColumn.columnName() +
                " = ?";

        try (PreparedStatement statement = currentConnection.prepareStatement(sql)) {
            statement.setObject(1, primaryKey);
            try (ResultSet result = statement.executeQuery()) {
                if (result.next()) {
                    T instance = entityClass.getConstructor().newInstance();
                    Field[] fields = entityClass.getDeclaredFields();
                    for (Field field : fields) {
                        if (field.isAnnotationPresent(MyColumn.class)) {
                            MyColumn column = field.getAnnotation(MyColumn.class);
                            Object value = result.getObject(column.columnName());
                            field.setAccessible(true);
                            field.set(instance, value);
                        }
                    }
                    return instance;
                }
            }
        } catch (SQLException e) {
            throw new SQLException(e);
        } catch (InvocationTargetException | InstantiationException | IllegalAccessException | NoSuchMethodException e) {
            throw new RuntimeException(e);
        }
        return null;
    }

    private static <T> Field getField(Class<T> entityClass, MyTable myTable) throws SQLException {
        if (myTable == null) {
            throw new SQLException("Entity " + entityClass.getName() + " does not have @MyTable annotation");
        }
        Field[] fields = entityClass.getDeclaredFields();
        Field idField = null;
        for (Field field : fields) {
            if (field.isAnnotationPresent(MyId.class)) {
                idField = field;
                break;
            }
        }
        if (idField == null) {
            throw new SQLException("Entity " + entityClass.getName() + " does not have @MyId annotation");
        }
        return idField;
    }

    @Override
    public void beginTransaction() throws SQLException {
        if (currentConnection != null) {
            throw new IllegalStateException("Transaction already started");
        }
        currentConnection = connectionPool.acquireConnection();
        currentConnection.setAutoCommit(false);
    }

    @Override
    public void commit() throws SQLException {
        if (currentConnection == null) {
            throw new SQLException("Transaction not started");
        }
        try {
            currentConnection.commit();
        } finally {
            if (currentConnection != null) {
                try {
                    currentConnection.setAutoCommit(true);
                    currentConnection.close();
                } catch (SQLException e) {
                    System.err.println("Warning: could not close connection: " + e.getMessage());
                } finally {
                    currentConnection = null;
                }
            }
        }
    }

    @Override
    public void rollback() throws SQLException {
        if (currentConnection == null) {
            throw new SQLException("Transaction not started");
        }
        try {
            currentConnection.rollback();
        } finally {
            if (currentConnection != null) {
                try {
                    currentConnection.setAutoCommit(true);
                    currentConnection.close();
                } catch (SQLException e) {
                    System.err.println("Warning: could not close connection: " + e.getMessage());
                } finally {
                    currentConnection = null;
                }
            }
        }
    }
}
