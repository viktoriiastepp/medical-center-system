package com.medicalcenter.model;

import jakarta.persistence.*;

/** A dentist or podiatrist, linked to the user account they log in with. */
@Entity
public class Specialist {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String name;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private SpecialtyType specialty;

    @OneToOne
    @JoinColumn(name = "user_account_id", unique = true)
    private UserAccount userAccount;

    protected Specialist() {
    }

    public Specialist(String name, SpecialtyType specialty, UserAccount userAccount) {
        this.name = name;
        this.specialty = specialty;
        this.userAccount = userAccount;
    }

    public boolean isAccount(UserAccount user) {
        return userAccount != null && user != null && userAccount.getUsername().equals(user.getUsername());
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public SpecialtyType getSpecialty() { return specialty; }
    public void setSpecialty(SpecialtyType specialty) { this.specialty = specialty; }
    public UserAccount getUserAccount() { return userAccount; }
    public void setUserAccount(UserAccount userAccount) { this.userAccount = userAccount; }
}
