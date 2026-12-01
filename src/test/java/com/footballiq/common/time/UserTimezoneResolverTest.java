package com.footballiq.common.time;

import com.footballiq.user.entity.User;
import com.footballiq.user.service.UserAccountService;
import org.junit.jupiter.api.Test;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.AuthorityUtils;

import java.time.ZoneId;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class UserTimezoneResolverTest {

    @Test
    void resolve_shouldUseTimezoneFromAuthenticatedUserProfile() {
        UserAccountService userAccountService = mock(UserAccountService.class);
        User user = new User();
        user.setTimezone("Asia/Tokyo");
        when(userAccountService.findByEmail("user@example.com")).thenReturn(Optional.of(user));
        UserTimezoneResolver resolver = new UserTimezoneResolver(userAccountService);

        ZoneId timezone = resolver.resolve(
                UsernamePasswordAuthenticationToken.authenticated("user@example.com", "credentials", AuthorityUtils.NO_AUTHORITIES)
        );

        assertEquals(ZoneId.of("Asia/Tokyo"), timezone);
    }

    @Test
    void resolve_shouldUseVietnamTimezoneForGuest() {
        UserAccountService userAccountService = mock(UserAccountService.class);
        UserTimezoneResolver resolver = new UserTimezoneResolver(userAccountService);
        AnonymousAuthenticationToken guest = new AnonymousAuthenticationToken(
                "test-key",
                "anonymousUser",
                AuthorityUtils.createAuthorityList("ROLE_ANONYMOUS")
        );

        assertEquals(ZoneId.of("Asia/Ho_Chi_Minh"), resolver.resolve(guest));
    }

    @Test
    void resolve_shouldFallbackWhenStoredTimezoneIsInvalid() {
        UserAccountService userAccountService = mock(UserAccountService.class);
        User user = new User();
        user.setTimezone("invalid/zone");
        when(userAccountService.findByEmail("user@example.com")).thenReturn(Optional.of(user));
        UserTimezoneResolver resolver = new UserTimezoneResolver(userAccountService);

        ZoneId timezone = resolver.resolve(
                UsernamePasswordAuthenticationToken.authenticated("user@example.com", "credentials", AuthorityUtils.NO_AUTHORITIES)
        );

        assertEquals(ZoneId.of("Asia/Ho_Chi_Minh"), timezone);
    }
}
