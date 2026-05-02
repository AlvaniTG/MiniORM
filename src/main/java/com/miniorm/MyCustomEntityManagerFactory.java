package com.miniorm;

public class MyCustomEntityManagerFactory implements CustomEntityManagerFactory {

    private static ConnectionPool connectionPool;
    private static MyCustomEntityManagerFactory instance = null;

    private MyCustomEntityManagerFactory() {
    }

    public synchronized static MyCustomEntityManagerFactory getInstance() {
        if (instance == null) {
            instance = new MyCustomEntityManagerFactory();
        }
        return instance;
    }

    @Override
    public CustomEntityManager createEntityManager() {
        if (MyCustomEntityManagerFactory.connectionPool == null) {
            throw new IllegalStateException("Factory has not been initialized");
        }
        return new MyCustomEntityManager(connectionPool);
    }

    public static void init(ConnectionPool connectionPool) {
        if (MyCustomEntityManagerFactory.connectionPool == null) {
            MyCustomEntityManagerFactory.connectionPool = connectionPool;
        } else {
            throw new IllegalStateException("Factory already initialized");
        }
    }

    @Override
    public void close() {
        connectionPool.shutdown();
    }
}
