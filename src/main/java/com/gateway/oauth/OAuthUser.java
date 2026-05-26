package com.gateway.oauth;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class OAuthUser {
    private String providerUserId;
    private String username;
    private String displayName;
    private String email;
}
