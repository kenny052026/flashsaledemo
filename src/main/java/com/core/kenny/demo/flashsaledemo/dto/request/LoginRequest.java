package com.core.kenny.demo.flashsaledemo.dto.request;

import jakarta.validation.constraints.NotBlank;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Data Transfer Object for authentication requests.
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class LoginRequest {
    /**
     * User identifier, can be an Email or Phone number.
     */
    @NotBlank(message = "Identity is required")
    private String identity;

    /**
     * Plain text password to be validated against the hashed version in the database.
     */
    @NotBlank(message = "Password is required")
    private String password;
}
