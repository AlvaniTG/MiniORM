package com.miniorm;

import java.sql.Connection;
import java.sql.SQLException;

public interface ConnectionPool {
    Connection acquireConnection(int timeout) throws SQLException;
    default Connection acquireConnection() throws SQLException {
        return acquireConnection(10);
    }
    void shutdown();
}
