package com.footballiq.user.service;

import com.footballiq.competition.repository.CountryRepository;
import com.footballiq.user.entity.User;
import com.footballiq.user.repository.UserRepository;
import org.junit.jupiter.api.Test;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class UserAccountServiceTest {

    @Test
    void promoteToAdmin_shouldChangeOnlyRoleForExistingUser() {
        UserRepository userRepository = mock(UserRepository.class);
        CountryRepository countryRepository = mock(CountryRepository.class);
        UserAccountService userAccountService = new UserAccountService(userRepository, countryRepository);
        User existing = new User();
        existing.setEmail("admin@example.com");
        existing.setRole("USER");
        existing.setPasswordHash("existing-password-hash");
        when(userRepository.findByEmail("admin@example.com"))
                .thenReturn(Optional.of(existing));
        when(userRepository.saveAndFlush(existing)).thenReturn(existing);

        User promoted = userAccountService.promoteToAdmin("admin@example.com");

        assertEquals("ADMIN", promoted.getRole());
        assertEquals("existing-password-hash", promoted.getPasswordHash());
        verify(userRepository).saveAndFlush(existing);
    }

    @Test
    void promoteToAdmin_shouldNotRewriteExistingAdmin() {
        UserRepository userRepository = mock(UserRepository.class);
        CountryRepository countryRepository = mock(CountryRepository.class);
        UserAccountService userAccountService = new UserAccountService(userRepository, countryRepository);
        User existing = new User();
        existing.setRole("ADMIN");
        when(userRepository.findByEmail("admin@example.com"))
                .thenReturn(Optional.of(existing));

        User promoted = userAccountService.promoteToAdmin("admin@example.com");

        assertEquals("ADMIN", promoted.getRole());
        verify(userRepository, org.mockito.Mockito.never()).saveAndFlush(existing);
    }
}
