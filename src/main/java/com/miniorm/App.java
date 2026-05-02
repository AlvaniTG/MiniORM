package com.miniorm;

import java.sql.SQLException;

/**
 * Hello world!
 *
 */
public class App 
{
    public static void main( String[] args ) throws SQLException {
        ConnectionPool pool = new MyCustomConnectionPool("jdbc:postgresql://localhost:5435/mojabaza", "admin", "admin", 10);
        MyCustomEntityManagerFactory.init(pool);
        CustomEntityManagerFactory emf = MyCustomEntityManagerFactory.getInstance();

        CustomEntityManager em = emf.createEntityManager();

//        try {
//            em.beginTransaction();
//            Employee employee = new Employee();
//            employee.setId(1L);
//            employee.setFullName("Jan Kowalski");
//            em.persist(employee);
//            em.commit();
//        } catch (Exception e) {
//            em.rollback();
//            e.printStackTrace();
//        }

        try {
            em.beginTransaction();
            Employee e = em.findById(Employee.class, 1);
            System.out.println(e);
            em.commit();
        } catch (Exception ex) {
            em.rollback();
            ex.printStackTrace();
        }
    }
}
