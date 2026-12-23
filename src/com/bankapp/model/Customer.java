package com.bankapp.model;

import java.time.LocalDate;

/** Immutable customer information. */
public class Customer {

    private final String name;
    private final String surname;
    private final String fatherName;
    private final String customerId;
    private final String gender;
    private final String homeAddress;
    private final String phoneNumber;
    private final String email;
    private final LocalDate dateOfBirth;

    public Customer(
            String name,
            String surname,
            String fatherName,
            String customerId,
            String gender,
            String homeAddress,
            String phoneNumber,
            String email,
            LocalDate dateOfBirth
    ) {
        this.name = requireText(name, "Name");
        this.surname = requireText(surname, "Surname");
        this.fatherName = fatherName == null ? "" : fatherName.trim();
        this.customerId = requireText(customerId, "Customer ID");
        this.gender = gender == null ? "" : gender.trim();
        this.homeAddress = homeAddress == null ? "" : homeAddress.trim();
        this.phoneNumber = phoneNumber == null ? "" : phoneNumber.trim();
        this.email = email == null ? "" : email.trim();
        this.dateOfBirth = dateOfBirth;
    }

    private static String requireText(String value, String field) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(field + " cannot be empty");
        }
        return value.trim();
    }

    public String getName() { return name; }
    public String getSurname() { return surname; }
    public String getFatherName() { return fatherName; }
    public String getCustomerId() { return customerId; }
    public String getGender() { return gender; }
    public String getHomeAddress() { return homeAddress; }

    /** Backward-compatible spelling used by the original project. */
    public String getHomeAdress() { return homeAddress; }

    public String getPhoneNumber() { return phoneNumber; }
    public String getEmail() { return email; }
    public LocalDate getDateOfBirth() { return dateOfBirth; }
}
