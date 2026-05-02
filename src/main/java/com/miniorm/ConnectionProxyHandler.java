package com.miniorm;

import java.lang.reflect.InvocationHandler;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.atomic.AtomicBoolean;

public class ConnectionProxyHandler implements InvocationHandler {

    private final Connection realConnection;
    private final AtomicBoolean isClosed = new AtomicBoolean(false);
    private final BlockingQueue<Connection> pool;

    public ConnectionProxyHandler(Connection realConnection, BlockingQueue<Connection> pool) {
        this.realConnection = realConnection;
        this.pool = pool;
    }

    @Override
    public Object invoke(Object proxy, Method method, Object[] args) throws Throwable {
        if ("close".equals(method.getName())) {
            if (isClosed.compareAndSet(false, true)) {
                if (!pool.offer(realConnection)) {
                    throw new SQLException("Error returning connection to pool");
                }
            }
            return null;
        }
        if (isClosed.get()) {
            throw new SQLException("Connection is already closed and returned to the pool");
        }
        try {
            return method.invoke(realConnection, args);
        } catch (InvocationTargetException e) {
            throw e.getCause();
        }
    }
}
