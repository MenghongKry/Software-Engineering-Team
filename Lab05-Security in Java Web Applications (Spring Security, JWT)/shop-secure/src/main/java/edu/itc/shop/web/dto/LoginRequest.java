package edu.itc.shop.web.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record LoginRequest(
        @NotBlank @Size(max = 40) String username,
        @NotBlank @Size(max = 72) String password) {

    /** Never print the password (e.g. in logs or error messages). */
    @Override
    public String toString() {
        return "LoginRequest[username=" + username + ", password=***]";
    }
}
