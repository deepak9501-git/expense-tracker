package com.expensetracker.dto;

import javax.validation.constraints.NotBlank;
import javax.validation.constraints.Size;

public class ProfileUpdateRequest {

    @NotBlank
    @Size(max = 100)
    private String name;

    @Size(max = 100)
    private String lastName;

    @Size(max = 30)
    private String phone;

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getLastName() {
        return lastName;
    }

    public void setLastName(String lastName) {
        this.lastName = lastName;
    }

    public String getPhone() {
        return phone;
    }

    public void setPhone(String phone) {
        this.phone = phone;
    }
}
