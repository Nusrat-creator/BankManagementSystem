package com.bankapp.model;
import java.time.*;



public class Customer {
    //name,Surname,father name,unique id,gender,homeadress,phoneNumber,email,dateOfBirth

    private final String name;
    private final String Surname;
    private final String fatherName;
    private final String customerId;
    private final String gender;
    private final String homeAdress;
    private final String phoneNumber;
    private final String email;
    private final LocalDate dateOfBirth;


    public Customer(String name,String Surname,String fatherName,
             String customerId,String gender, String homeAdress,String phoneNumber,
             String email,LocalDate dateOfBirth){
        this.name = name;
        this.Surname = Surname;
        this.fatherName = fatherName;
        this.customerId = customerId;
        this.gender = gender;
        this.homeAdress = homeAdress;
        this.phoneNumber = phoneNumber;
        this.email = email;
        this.dateOfBirth = dateOfBirth;
    }

    public LocalDate getDateOfBirth() {
        return dateOfBirth;
    }

    public String getEmail() {
        return email;
    }

    public String getPhoneNumber() {
        return phoneNumber;
    }

    public String getHomeAdress() {
        return homeAdress;
    }

    public String getGender() {
        return gender;
    }

    public String getCustomerId() {
        return customerId;
    }

    public String getFatherName() {
        return fatherName;
    }

    public String getSurname() {
        return Surname;
    }

    public String getName() {
        return name;
    }
}
