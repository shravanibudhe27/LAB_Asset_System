package com.college.labasset.model;

import jakarta.persistence.*;

@Entity
@Table(name = "lab")
public class Lab {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String location;

    @Column(unique = true, nullable = false)
    private String code;

    @Column(nullable = false)
    private String incharge;



    // --- Getters ---

    public Long getId() {
        return id;
    }

    public String getLocation() {
        return location;
    }

    public String getCode() {
        return code;
    }

    public String getIncharge() {
        return incharge;
    }

    // --- Setters ---

    public void setLocation(String location) {
        this.location = location;
    }

    public void setCode(String code) {
        this.code = code;
    }

    public void setIncharge(String incharge) {
        this.incharge = incharge;
    }
}