package com.core.kenny.demo.flashsaledemo.security;

import com.core.kenny.demo.flashsaledemo.entity.User;
import com.core.kenny.demo.flashsaledemo.service.UserService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

import java.util.Collections;

/**
 * Custom implementation of Spring Security's UserDetailsService.
 * This class is responsible for loading user-specific data during authentication.
 */
@Service
@RequiredArgsConstructor
public class CustomUserDetailsService implements UserDetailsService {

    private final UserService userService;

    /**
     * Locates the user based on the identity (Email or Phone).
     *
     * @param userId The user's email or phone number.
     * @return A fully populated UserDetails object for Spring Security.
     * @throws UsernameNotFoundException if the user could not be found.
     */
    @Override
    public UserDetails loadUserByUsername(String userId) throws UsernameNotFoundException {
        // userService.findUserByIdentity should throw an exception if not found,
        // or you can handle the null check here.
        User user = userService.findUserById(Long.parseLong(userId));

        return new org.springframework.security.core.userdetails.User(
                userId, // Using the User ID as the principal "username"
                user.getPasswordHash(),
                Collections.emptyList() // Add roles/authorities here if needed (e.g., ROLE_USER)
        );
    }
}