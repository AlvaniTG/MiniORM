package com.miniorm;

import org.junit.jupiter.api.*;

import java.sql.SQLException;

import static org.junit.jupiter.api.Assertions.*;

@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
public class MyCustomEntityManagerTest {
    private CustomEntityManager em;

    @BeforeAll
    static void setupFactory() throws SQLException {
        ConnectionPool pool = new MyCustomConnectionPool("jdbc:postgresql://localhost:5435/mojabaza", "admin", "admin", 5);
        MyCustomEntityManagerFactory.init(pool);
    }

    @BeforeEach
    void setupEntityManager() {
        em = MyCustomEntityManagerFactory.getInstance().createEntityManager();
    }

    @Test
    @Order(1)
    @DisplayName("Powinien znaleźć istniejącego pracownika (Jan Kowalski)")
    void testFindById_ExistingRecord() throws SQLException {
        em.beginTransaction();

        Employee employee = em.findById(Employee.class, 1L); // L na końcu bo to typ Long

        assertNotNull(employee, "Pracownik o ID 1 nie powinien być null");
        assertEquals(1L, employee.getId(), "ID powinno wynosić 1");
        assertEquals("Jan Kowalski", employee.getFullName(), "Imię i nazwisko powinno się zgadzać");

        em.commit();
    }

    @Test
    @Order(2)
    @DisplayName("Powinien zwrócić null dla nieistniejącego ID")
    void testFindById_NonExistingRecord() throws SQLException {
        em.beginTransaction();

        Employee employee = em.findById(Employee.class, 9999L);

        assertNull(employee, "Dla nieistniejącego ID manager powinien zwrócić null");

        em.commit();
    }

    @Test
    @Order(3)
    @DisplayName("Powinien rzucić wyjątek przy próbie odczytu bez transakcji")
    void testFindById_WithoutTransaction() {
        SQLException exception = assertThrows(SQLException.class, () -> {
            em.findById(Employee.class, 1L);
        });
        assertEquals("Transaction not started", exception.getMessage());
    }

    // ---------------------------------------------------------
    // TESTY ZAPISU I TRANSAKCJI (INSERT / COMMIT / ROLLBACK)
    // ---------------------------------------------------------

    @Test
    @Order(4)
    @DisplayName("Powinien zapisać nowego pracownika do bazy (Commit)")
    void testPersistAndCommit_Success() throws SQLException {
        // 1. Zapisujemy
        em.beginTransaction();
        Employee newEmp = new Employee();
        newEmp.setId(2L);
        newEmp.setFullName("Anna Nowak");
        em.persist(newEmp);
        em.commit(); // Zapisane na stałe

        // 2. Otwieramy nową transakcję, żeby sprawdzić czy faktycznie tam jest
        CustomEntityManager emVerify = MyCustomEntityManagerFactory.getInstance().createEntityManager();
        emVerify.beginTransaction();

        Employee dbEmp = emVerify.findById(Employee.class, 2L);

        assertNotNull(dbEmp, "Pracownik powinien znajdować się w bazie po commicie");
        assertEquals("Anna Nowak", dbEmp.getFullName());

        emVerify.commit();
    }

    @Test
    @Order(5)
    @DisplayName("Powinien cofnąć zmiany po Rollbacku")
    void testRollback_DiscardsChanges() throws SQLException {
        em.beginTransaction();
        Employee badEmp = new Employee();
        badEmp.setId(3L);
        badEmp.setFullName("Zły Pracownik");
        em.persist(badEmp);

        em.rollback(); // Cofa zmiany!

        // Sprawdzamy w nowej transakcji
        CustomEntityManager emVerify = MyCustomEntityManagerFactory.getInstance().createEntityManager();
        emVerify.beginTransaction();

        Employee dbEmp = emVerify.findById(Employee.class, 3L);

        assertNull(dbEmp, "Pracownik o ID 3 nie powinien istnieć, bo zrobiliśmy rollback");

        emVerify.commit();
    }

    @Test
    @Order(6)
    @DisplayName("Powinien rzucić wyjątek przy próbie zapisu bez transakcji")
    void testPersist_WithoutTransaction() {
        Employee emp = new Employee();
        emp.setId(4L);
        emp.setFullName("Test");

        SQLException exception = assertThrows(SQLException.class, () -> {
            em.persist(emp);
        });
        assertEquals("Transaction not started", exception.getMessage());
    }

    // Klasa bez adnotacji do testu
    class InvalidEntity {
        private String name;
    }

    @Test
    @Order(7)
    @DisplayName("Powinien rzucić wyjątek jeśli klasa nie ma @MyTable")
    void testPersist_MissingMyTableAnnotation() throws SQLException {
        em.beginTransaction();
        InvalidEntity invalid = new InvalidEntity();

        SQLException exception = assertThrows(SQLException.class, () -> {
            em.persist(invalid);
        });

        assertTrue(exception.getMessage().contains("does not have @MyTable annotation"));
        em.rollback();
    }
}
