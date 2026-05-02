package com.miniorm;

import java.lang.reflect.Proxy;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.TimeUnit;

public class MyCustomConnectionPool implements ConnectionPool {

    private final BlockingQueue<Connection> connections;

    public MyCustomConnectionPool(String url, String username, String password, int numberOfConnections) throws SQLException {
        connections = new  ArrayBlockingQueue<>(numberOfConnections, true);
        for (int i = 0; i < numberOfConnections; i++) {
            connections.add(DriverManager.getConnection(url, username, password));
        }
    }

    @Override
    public Connection acquireConnection(int timeout) throws SQLException {
        try {
            Connection connection = connections.poll(timeout, TimeUnit.SECONDS);
            if (connection == null) {
                throw new SQLException("Connection timeout");
            }
            ConnectionProxyHandler connectionProxyHandler = new ConnectionProxyHandler(connection,  connections);
            return (Connection) Proxy.newProxyInstance(
                    Connection.class.getClassLoader(),
                    new Class[]{Connection.class},
                    connectionProxyHandler
            );
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new SQLException("Pool interrupted");
        }
    }

    @Override
    public void shutdown() {
        connections.forEach(connection -> {
            try {
                connection.close();
            } catch (SQLException e) {
                throw new RuntimeException(e);
            }
        });
    }
}
