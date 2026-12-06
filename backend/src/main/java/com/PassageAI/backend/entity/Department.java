package com.PassageAI.backend.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

@Entity
@Table(name = "departments")
public class Department extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "hospital_id", nullable = false)
    private Hospital hospital;

    @Column(nullable = false, length = 160)
    private String name;

    @Column(columnDefinition = "TEXT")
    private String description;

    @Column(columnDefinition = "TEXT")
    private String services;

    protected Department() {
        // Required by JPA.
    }

    public Department(Hospital hospital, String name, String description, String services) {
        attachTo(hospital);
        updateDetails(name, description, services);
    }

    public void updateDetails(String name, String description, String services) {
        this.name = name;
        this.description = description;
        this.services = services;
    }

    /**
     * Used by admin updates; creation goes through the constructor or
     * {@link Hospital#addDepartment(Department)}.
     */
    public void moveTo(Hospital hospital) {
        this.hospital = hospital;
    }

    void attachTo(Hospital hospital) {
        this.hospital = hospital;
    }

    public Hospital getHospital() {
        return hospital;
    }

    public String getName() {
        return name;
    }

    public String getDescription() {
        return description;
    }

    public String getServices() {
        return services;
    }
}
