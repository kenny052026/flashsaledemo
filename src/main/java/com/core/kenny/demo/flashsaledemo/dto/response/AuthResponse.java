package com.core.kenny.demo.flashsaledemo.dto.response;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Data Transfer Object returned upon successful authentication.
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class AuthResponse {
    /**
     * The JWT access token to be included in the Authorization header for subsequent requests.
     */
    private String accessToken;

    /**
     * The type of the token, typically "Bearer".
     */
    private String tokenType = "Bearer";
}
