package com.voltex.userservice.dto;

import com.voltex.userservice.enums.UserRole;
import lombok.Getter;
import lombok.Setter;

@Setter
@Getter
public class LoginResponse {

    private String accessToken;
    private String tokenType;
    private Long userId;
    private String email;
    private UserRole role;

    public LoginResponse(String accessToken, String tokenType, Long userId, String email, UserRole role) {
        this.accessToken = accessToken;
        this.tokenType = tokenType;
        this.userId = userId;
        this.email = email;
        this.role = role;
    }
}
