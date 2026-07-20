package com.expensetracker.dto;

import com.expensetracker.entity.Role;
import com.expensetracker.entity.User;

import java.math.BigDecimal;

public class UserResponse {

    private Long id;
    private String email;
    private String name;
    private String lastName;
    private Role role;
    private String phone;
    private boolean enabled;
    private BigDecimal loanCreditLimit;
    private BigDecimal loanOutstanding;
    private BigDecimal loanAvailable;

    public static UserResponse from(User user) {
        UserResponse r = new UserResponse();
        r.id = user.getId();
        r.email = user.getEmail();
        r.name = user.getName();
        r.lastName = user.getLastName();
        r.role = user.getRole();
        r.phone = user.getPhone();
        r.enabled = user.isEnabled();
        r.loanCreditLimit = user.getLoanCreditLimit();
        r.loanOutstanding = user.getLoanOutstanding();
        r.loanAvailable = user.getLoanCreditLimit().subtract(user.getLoanOutstanding()).max(BigDecimal.ZERO);
        return r;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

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

    public Role getRole() {
        return role;
    }

    public void setRole(Role role) {
        this.role = role;
    }

    public String getPhone() {
        return phone;
    }

    public void setPhone(String phone) {
        this.phone = phone;
    }

    public boolean isEnabled() {
        return enabled;
    }

    public void setEnabled(boolean enabled) {
        this.enabled = enabled;
    }

    public BigDecimal getLoanCreditLimit() {
        return loanCreditLimit;
    }

    public void setLoanCreditLimit(BigDecimal loanCreditLimit) {
        this.loanCreditLimit = loanCreditLimit;
    }

    public BigDecimal getLoanOutstanding() {
        return loanOutstanding;
    }

    public void setLoanOutstanding(BigDecimal loanOutstanding) {
        this.loanOutstanding = loanOutstanding;
    }

    public BigDecimal getLoanAvailable() {
        return loanAvailable;
    }

    public void setLoanAvailable(BigDecimal loanAvailable) {
        this.loanAvailable = loanAvailable;
    }
}
