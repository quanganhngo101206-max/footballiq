package com.footballiq.auth.dto;

import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public class UserProfileUpdateRequest {

    @Size(max = 10, message = "Preferred language must not exceed 10 characters")
    @Pattern(regexp = "^[a-z]{2}(-[A-Z]{2})?$", message = "Preferred language must be a valid ISO 639-1 code (e.g. en, en-US, vi)")
    private String preferredLanguage;

    @Size(max = 64, message = "Timezone must not exceed 64 characters")
    private String timezone;

    private Long preferredCountryId;

    public UserProfileUpdateRequest() {
    }

    public String getPreferredLanguage() {
        return preferredLanguage;
    }

    public void setPreferredLanguage(String preferredLanguage) {
        this.preferredLanguage = preferredLanguage;
    }

    public String getTimezone() {
        return timezone;
    }

    public void setTimezone(String timezone) {
        this.timezone = timezone;
    }

    public Long getPreferredCountryId() {
        return preferredCountryId;
    }

    public void setPreferredCountryId(Long preferredCountryId) {
        this.preferredCountryId = preferredCountryId;
    }
}