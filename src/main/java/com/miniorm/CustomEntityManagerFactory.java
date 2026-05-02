package com.miniorm;

import java.sql.SQLException;

public interface CustomEntityManagerFactory {

    CustomEntityManager createEntityManager();
    void close();
}
