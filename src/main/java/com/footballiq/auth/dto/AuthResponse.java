package com.footballiq.auth.dto;

public class AuthResponse {

    private String email;
    private String role;
    private String preferredCountryCode;
    private String preferredCountryName;
    private String preferredLanguage;
    private String timezone;

    public AuthResponse() {
    }

    public AuthResponse(String email, String role) {
        this.email = email;
        this.role = role;
    }

    public AuthResponse(String email, String role, String preferredCountryCode, String preferredCountryName, String preferredLanguage, String timezone) {
        this.email = email;
        this.role = role;
        this.preferredCountryCode = preferredCountryCode;
        this.preferredCountryName = preferredCountryName;
        this.preferredLanguage = preferredLanguage;
        this.timezone = timezone;
    }

    public String getEmail() {
        return email;
    }

    public String getRole() {
        return role;
    }

    public String getPreferredCountryCode() {
        return preferredCountryCode;
    }

    public String getPreferredCountryName() {
        return preferredCountryName;
    }

    public String getPreferredLanguage() {
        return preferredLanguage;
    }

    public String getTimezone() {
        return timezone;
    }
}