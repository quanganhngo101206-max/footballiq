package com.footballiq.user.service;

import com.footballiq.auth.dto.UserProfileUpdateRequest;
import com.footballiq.common.exception.BusinessException;
import com.footballiq.competition.entity.Country;
import com.footballiq.competition.repository.CountryRepository;
import com.footballiq.user.entity.User;
import com.footballiq.user.repository.UserRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.ZoneId;
import java.util.Optional;

@Service
public class UserAccountService {

    private final UserRepository userRepository;
    private final CountryRepository countryRepository;

    public UserAccountService(UserRepository userRepository, CountryRepository countryRepository) {
        this.userRepository = userRepository;
        this.countryRepository = countryRepository;
    }

    public Optional<User> findByEmail(String email) {
        return userRepository.findByEmail(email);
    }

    public boolean existsByEmail(String email) {
        return userRepository.existsByEmail(email);
    }

    @Transactional
    public User createUser(String email, String passwordHash) {

        User user = new User();

        user.setEmail(email);
        user.setPasswordHash(passwordHash);
        user.setRole("USER");
        user.setEnabled(true);

        return userRepository.saveAndFlush(user);
    }

    @Transactional
    public User createAdminUser(String email, String passwordHash) {
        User user = new User();
        user.setEmail(email);
        user.setPasswordHash(passwordHash);
        user.setRole("ADMIN");
        user.setEnabled(true);

        return userRepository.saveAndFlush(user);
    }

    @Transactional
    public User promoteToAdmin(String email) {
        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new IllegalStateException(
                        "Configured account was not found for Admin promotion."
                ));

        if (!"ADMIN".equals(user.getRole())) {
            user.setRole("ADMIN");
            return userRepository.saveAndFlush(user);
        }

        return user;
    }

    @Transactional(readOnly = true)
    public User getProfile(String email) {
        return userRepository.findByEmail(email)
                .orElseThrow(() -> new BusinessException("User not found", HttpStatus.NOT_FOUND));
    }

    @Transactional
    public User updateProfile(String email, UserProfileUpdateRequest request) {
        User user = getProfile(email);

        if (request.getPreferredCountryId() != null) {
            Country country = countryRepository.findById(request.getPreferredCountryId())
                    .orElseThrow(() -> new BusinessException("Country not found", HttpStatus.NOT_FOUND));
            user.setPreferredCountry(country);
        }

        if (request.getPreferredLanguage() != null && !request.getPreferredLanguage().isBlank()) {
            user.setPreferredLanguage(request.getPreferredLanguage().trim());
        }

        if (request.getTimezone() != null && !request.getTimezone().isBlank()) {
            String tz = request.getTimezone().trim();
            try {
                ZoneId.of(tz);
            } catch (Exception e) {
                throw new BusinessException("Invalid timezone ID", HttpStatus.BAD_REQUEST);
            }
            user.setTimezone(tz);
        }

        return userRepository.saveAndFlush(user);
    }
}