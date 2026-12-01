package com.medicalcenter.model;

import jakarta.persistence.*;
import java.time.LocalDate;

/** The shared patient record (Appendix A). @Version adds optimistic locking on top of RecordLock. */
@Entity
public class Patient {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true)
    private String code;

    @Column(nullable = false)
    private String firstName;

    @Column(nullable = false)
    private String lastName;

    private LocalDate dateOfBirth;
    private String phone;

    @Column(unique = true)
    private String email;

    private String address;
    private String emergencyContact;

    @Column(length = 2000)
    private String medicalInformation;

    private LocalDate registrationDate;

    @Version
    private Long version;

    protected Patient() {
    }

    public Patient(String code, String firstName, String lastName, LocalDate dateOfBirth, String phone,
                   String email, String address, String emergencyContact, String medicalInformation,
                   LocalDate registrationDate) {
        this.code = code;
        this.firstName = firstName;
        this.lastName = lastName;
        this.dateOfBirth = dateOfBirth;
        this.phone = phone;
        this.email = email;
        this.address = address;
        this.emergencyContact = emergencyContact;
        this.medicalInformation = medicalInformation;
        this.registrationDate = registrationDate;
    }

    public String getFullName() {
        return firstName + " " + lastName;
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getCode() { return code; }
    public String getFirstName() { return firstName; }
    public void setFirstName(String firstName) { this.firstName = firstName; }
    public String getLastName() { return lastName; }
    public void setLastName(String lastName) { this.lastName = lastName; }
    public LocalDate getDateOfBirth() { return dateOfBirth; }
    public void setDateOfBirth(LocalDate dateOfBirth) { this.dateOfBirth = dateOfBirth; }
    public String getPhone() { return phone; }
    public void setPhone(String phone) { this.phone = phone; }
    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }
    public String getAddress() { return address; }
    public void setAddress(String address) { this.address = address; }
    public String getEmergencyContact() { return emergencyContact; }
    public void setEmergencyContact(String emergencyContact) { this.emergencyContact = emergencyContact; }
    public String getMedicalInformation() { return medicalInformation; }
    public void setMedicalInformation(String medicalInformation) { this.medicalInformation = medicalInformation; }
    public LocalDate getRegistrationDate() { return registrationDate; }
    public Long getVersion() { return version; }
}
