package com.bankapp.repository;

import java.sql.Connection;

public class DatabaseConnectionCheck {

    public static void main(String[] args) {

        try (Connection connection = Database.getConnection()) {

            System.out.println("PostgreSQL connection successful!");
            System.out.println(
                    connection.getMetaData().getDatabaseProductName()
            );

        } catch (Exception e) {
            e.printStackTrace();
        }
    }
}