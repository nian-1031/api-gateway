package com.gateway.oauth;

public interface OAuthProvider {

    String getName();

    boolean isEnabled();

    String getAuthorizationUrl(String state, String redirectUri);

    OAuthToken exchangeToken(String code, String redirectUri);

    OAuthUser getUserInfo(OAuthToken token);

    /** The User entity field name for this provider's ID, e.g. "githubId" */
    String getProviderIdField();
}
