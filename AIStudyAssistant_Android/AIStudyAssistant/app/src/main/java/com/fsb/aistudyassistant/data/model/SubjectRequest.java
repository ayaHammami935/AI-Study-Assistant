package com.fsb.aistudyassistant.data.model;

public class SubjectRequest {

    private String name;
    private String color;

    public SubjectRequest(String name, String color) {
        this.name = name;
        this.color = color;
    }

    public String getName() {
        return name;
    }

    public String getColor() {
        return color;
    }
}
