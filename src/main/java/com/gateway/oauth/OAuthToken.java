package com.gateway.oauth;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class OAuthToken {
    private String accessToken;
    private String tokenType;
    private String scope;
    private String refreshToken;
    private Integer expiresIn;
}
