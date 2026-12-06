package com.davidrdz.gymcrm.web.security;

import java.nio.charset.StandardCharsets;
import java.util.Base64;

public final class BasicAuth {
    private BasicAuth() {}

    public static String header(String username, String password) {
        String credentials = username + ":" + password;
        return "Basic " + Base64.getEncoder().encodeToString(credentials.getBytes(StandardCharsets.UTF_8));
    }
}