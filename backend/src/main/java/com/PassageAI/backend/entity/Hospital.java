package com.PassageAI.backend.entity;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "hospitals")
public class Hospital extends BaseEntity {

    @Column(nullable = false, length = 180)
    private String name;

    @Column(nullable = false, length = 80)
    private String country;

    @Column(nullable = false, length = 80)
    private String city;

    @Column(length = 255)
    private String address;

    @Column(length = 255)
    private String website;

    @OneToMany(mappedBy = "hospital", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<Department> departments = new ArrayList<>();

    protected Hospital() {
        // Required by JPA.
    }

    public Hospital(String name, String country, String city, String address, String website) {
        updateDetails(name, country, city, address, website);
    }

    public void updateDetails(String name, String country, String city, String address,
                              String website) {
        this.name = name;
        this.country = country;
        this.city = city;
        this.address = address;
        this.website = website;
    }

    public void addDepartment(Department department) {
        department.attachTo(this);
        departments.add(department);
    }

    public void removeDepartment(Department department) {
        departments.remove(department);
    }

    public String getName() {
        return name;
    }

    public String getCountry() {
        return country;
    }

    public String getCity() {
        return city;
    }

    public String getAddress() {
        return address;
    }

    public String getWebsite() {
        return website;
    }

    public List<Department> getDepartments() {
        return departments;
    }
}
