package com.PassageAI.backend.entity;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;
import java.util.ArrayList;
import java.util.List;

/**
 * Reference data owned by admins. Programs are part of the university
 * aggregate; scholarships may optionally point at a university.
 */
@Entity
@Table(name = "universities")
public class University extends BaseEntity {

    @Column(nullable = false, length = 180)
    private String name;

    @Column(nullable = false, length = 80)
    private String country;

    @Column(nullable = false, length = 80)
    private String city;

    @Column(length = 255)
    private String website;

    private Integer ranking;

    @Column(columnDefinition = "TEXT")
    private String description;

    @Column(nullable = false)
    private boolean active = true;

    @OneToMany(mappedBy = "university", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<Program> programs = new ArrayList<>();

    @OneToMany(mappedBy = "university")
    private List<Scholarship> scholarships = new ArrayList<>();

    protected University() {
        // Required by JPA.
    }

    public University(String name, String country, String city, String website,
                      Integer ranking, String description, boolean active) {
        updateDetails(name, country, city, website, ranking, description, active);
    }

    public void updateDetails(String name, String country, String city, String website,
                              Integer ranking, String description, boolean active) {
        this.name = name;
        this.country = country;
        this.city = city;
        this.website = website;
        this.ranking = ranking;
        this.description = description;
        this.active = active;
    }

    public void addProgram(Program program) {
        program.attachTo(this);
        programs.add(program);
    }

    public void removeProgram(Program program) {
        programs.remove(program);
    }

    public void addScholarship(Scholarship scholarship) {
        scholarship.attachTo(this);
        scholarships.add(scholarship);
    }

    public void removeScholarship(Scholarship scholarship) {
        scholarships.remove(scholarship);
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

    public String getWebsite() {
        return website;
    }

    public Integer getRanking() {
        return ranking;
    }

    public String getDescription() {
        return description;
    }

    public boolean isActive() {
        return active;
    }

    public List<Program> getPrograms() {
        return programs;
    }

    public List<Scholarship> getScholarships() {
        return scholarships;
    }
}
