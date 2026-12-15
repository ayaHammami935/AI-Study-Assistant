package com.fsb.aistudyassistant.data.model;

public class RegisterRequest {
    private final String firstName;
    private final String lastName;
    private final String email;
    private final String password;
    public RegisterRequest(String firstName, String lastName, String email, String password) {
        this.firstName = firstName; this.lastName = lastName; this.email = email; this.password = password;
    }
}
