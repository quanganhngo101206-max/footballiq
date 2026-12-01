package com.footballiq.common.time;

import com.footballiq.user.entity.User;
import com.footballiq.user.service.UserAccountService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Component;

import java.time.DateTimeException;
import java.time.ZoneId;

@Component
public class UserTimezoneResolver {

    private static final Logger log = LoggerFactory.getLogger(UserTimezoneResolver.class);
    public static final ZoneId GUEST_TIMEZONE = ZoneId.of("Asia/Ho_Chi_Minh");

    private final UserAccountService userAccountService;

    public UserTimezoneResolver(UserAccountService userAccountService) {
        this.userAccountService = userAccountService;
    }

    public ZoneId resolve(Authentication authentication) {
        if (authentication == null
                || !authentication.isAuthenticated()
                || authentication instanceof AnonymousAuthenticationToken) {
            return GUEST_TIMEZONE;
        }

        User user = userAccountService.findByEmail(authentication.getName())
                .orElseThrow(() -> new IllegalStateException("Authenticated user profile is unavailable"));
        String timezone = user.getTimezone();
        if (timezone == null || timezone.isBlank()) {
            log.warn("Authenticated user profile has no timezone; using guest timezone");
            return GUEST_TIMEZONE;
        }

        try {
            return ZoneId.of(timezone.trim());
        } catch (DateTimeException exception) {
            log.warn("Authenticated user profile has an invalid timezone; using guest timezone");
            return GUEST_TIMEZONE;
        }
    }
}
