package com.miniorm;

@MyTable(tableName = "employees")
public class Employee {

    @MyColumn(columnName = "id")
    @MyId
    private Long id;

    @MyColumn(columnName = "full_name")
    private String fullName;

    public Employee() {

    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getFullName() {
        return fullName;
    }

    public void setFullName(String fullName) {
        this.fullName = fullName;
    }

    @Override
    public String toString() {
        return "Employee [id=" + id + ", fullName=" + fullName + "]";
    }
}
