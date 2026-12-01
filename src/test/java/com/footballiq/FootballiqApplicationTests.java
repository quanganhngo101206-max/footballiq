package com.footballiq;

import com.footballiq.analysis.service.AnalysisService;
import com.footballiq.auth.dto.RegisterRequest;
import com.footballiq.auth.service.AuthService;
import com.footballiq.common.exception.BusinessException;
import com.footballiq.common.exception.ResourceNotFoundException;
import com.footballiq.common.time.UserTimezoneResolver;
import com.footballiq.competition.dto.CompetitionDetailResponse;
import com.footballiq.competition.dto.CompetitionSeasonDetailResponse;
import com.footballiq.competition.dto.CompetitionSeasonOption;
import com.footballiq.competition.service.CompetitionService;
import com.footballiq.competition.service.CompetitionSeasonService;
import com.footballiq.match.dto.MatchListResponse;
import com.footballiq.match.service.MatchService;
import com.footballiq.user.repository.UserRepository;
import com.footballiq.user.service.UserAccountService;
import jakarta.servlet.http.HttpServletRequest;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.dao.DataIntegrityViolationException;

import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.mock.web.MockHttpSession;

import static org.mockito.Mockito.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;

import java.time.Instant;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.*;

import static org.junit.jupiter.api.Assertions.*;


@SpringBootTest
@AutoConfigureMockMvc
class FootballiqApplicationTests {

    @Autowired
    private UserAccountService userAccountService;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private AuthService authService;

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private AnalysisService analysisService;

    @MockitoBean
    private MatchService matchService;

    @MockitoBean
    private CompetitionService competitionService;

    @MockitoBean
    private CompetitionSeasonService competitionSeasonService;

    @Test
    void contextLoads() {
    }

    @Test
    void database_shouldRejectDuplicateEmailWithExpectedConstraint() {
        // Arrange
        String email = "test-" + UUID.randomUUID() + "@example.com";
        String passwordHash = "test-password-hash";

        try {
            // Lần đầu: tạo tài khoản thành công
            userAccountService.createUser(email, passwordHash);

            // Act: lần thứ hai dùng cùng email
            DataIntegrityViolationException exception = assertThrows(DataIntegrityViolationException.class, () -> userAccountService.createUser(email, passwordHash));

            // Assert: kiểm tra tên constraint trong chuỗi nguyên nhân
            StringBuilder causes = new StringBuilder();
            Throwable current = exception;

            while (current != null) {
                causes.append(current.getMessage()).append("\n");
                current = current.getCause();
            }

            assertTrue(causes.toString().contains("UQ_users_email"), () -> "Không tìm thấy constraint UQ_users_email trong exception:\n" + causes);

        } finally {
            // Dọn tài khoản thử nghiệm
            userRepository.findByEmail(email).ifPresent(userRepository::delete);
        }
    }

    @Test
    void concurrentRegistration_shouldAllowOnlyOneAccountPerEmail() throws Exception {
        // Arrange
        String email = "race-" + UUID.randomUUID() + "@example.com";

        CountDownLatch ready = new CountDownLatch(2);
        CountDownLatch start = new CountDownLatch(1);

        ExecutorService executor = Executors.newFixedThreadPool(2);

        try {
            // Mỗi luồng thực hiện một request đăng ký
            Future<Integer> firstRequest = executor.submit(() -> {
                ready.countDown();
                if (!start.await(10, TimeUnit.SECONDS)) {
                    throw new IllegalStateException("First request timed out");
                }

                return registerAndGetStatus(email);
            });

            Future<Integer> secondRequest = executor.submit(() -> {
                ready.countDown();
                if (!start.await(10, TimeUnit.SECONDS)) {
                    throw new IllegalStateException("Second request timed out");
                }

                return registerAndGetStatus(email);
            });

            // Đảm bảo cả hai luồng đã sẵn sàng
            assertTrue(ready.await(10, TimeUnit.SECONDS));

            // Cho hai request bắt đầu cùng lúc
            start.countDown();

            int firstStatus = firstRequest.get(30, TimeUnit.SECONDS);
            int secondStatus = secondRequest.get(30, TimeUnit.SECONDS);

            // Assert: một request 201, một request 409
            assertEquals(Set.of(201, 409), Set.of(firstStatus, secondStatus));

            // Database chỉ có một tài khoản với email này
            assertTrue(userRepository.findByEmail(email).isPresent());

        } finally {
            start.countDown();
            executor.shutdownNow();
            executor.awaitTermination(10, TimeUnit.SECONDS);

            // Dọn dữ liệu thử nghiệm
            userRepository.findByEmail(email).ifPresent(userRepository::delete);
        }
    }

    private int registerAndGetStatus(String email) {
        RegisterRequest request = new RegisterRequest();
        request.setEmail(email);
        request.setPassword("Password123");

        try {
            authService.register(request);
            return 201;
        } catch (BusinessException exception) {
            return exception.getStatus().value();
        }
    }

    @Test
    void authenticationFlow_shouldRegisterLoginGetMeAndLogout() throws Exception {
        // Arrange
        String email = "e2e-" + UUID.randomUUID() + "@example.com";
        String password = "Password123";

        try {
            // 1. Register
            mockMvc.perform(post("/api/v1/auth/register").with(csrf()).contentType(MediaType.APPLICATION_JSON).content("""
                    {
                        "email": "%s",
                        "password": "%s"
                    }
                    """.formatted(email, password))).andExpect(status().isCreated()).andExpect(jsonPath("$.success").value(true)).andExpect(jsonPath("$.data.email").value(email));

            // 2. Login
            MvcResult loginResult = mockMvc.perform(post("/api/v1/auth/login").with(csrf()).contentType(MediaType.APPLICATION_JSON).content("""
                    {
                        "email": "%s",
                        "password": "%s"
                    }
                    """.formatted(email, password))).andExpect(status().isOk()).andExpect(jsonPath("$.success").value(true)).andExpect(jsonPath("$.data.email").value(email)).andReturn();

            // Lấy session sau khi đăng nhập
            MockHttpSession session = (MockHttpSession) loginResult.getRequest().getSession(false);

            assertNotNull(session, "Login phải tạo HTTP session");

            // 3. GET /me khi đã đăng nhập
            mockMvc.perform(get("/api/v1/auth/me").session(session)).andExpect(status().isOk()).andExpect(jsonPath("$.data.email").value(email));

            // 4. Logout
            mockMvc.perform(post("/api/v1/auth/logout").session(session).with(csrf())).andExpect(status().isOk());

            mockMvc.perform(get("/api/v1/auth/me")).andDo(result -> {
                HttpServletRequest request = result.getRequest();

                System.out.println("===== SECURITY MATCHER DEBUG =====");
                System.out.println("Request URI : " + request.getRequestURI());
                System.out.println("Context Path: " + request.getContextPath());
                System.out.println("Servlet Path: " + request.getServletPath());
                System.out.println("Status      : " + result.getResponse().getStatus());
                System.out.println("Content-Type: " + result.getResponse().getContentType());
                System.out.println("Body        : " + result.getResponse().getContentAsString());
                System.out.println("==================================");
            });
// Kiểm tra lại bằng session cũ
            mockMvc.perform(get("/api/v1/auth/me").session(session)).andDo(org.springframework.test.web.servlet.result.MockMvcResultHandlers.print()).andExpect(status().isUnauthorized());
        } finally {
            // Dọn tài khoản thử nghiệm
            userRepository.findByEmail(email).ifPresent(userRepository::delete);
        }
    }


    @Test
    void guest_shouldReceive401WhenCreatingAnalysis() throws Exception {
        mockMvc.perform(post("/api/v1/admin/matches/1/analysis").with(csrf())).andExpect(status().isUnauthorized());

        verifyNoInteractions(analysisService);
    }

    @Test
    void user_shouldReceive403WhenCreatingAnalysis() throws Exception {
        mockMvc.perform(post("/api/v1/admin/matches/1/analysis").with(user("normal-user").roles("USER")).with(csrf())).andExpect(status().isForbidden());

        verifyNoInteractions(analysisService);
    }

    @Test
    void admin_shouldBeAllowedToCreateAnalysis() throws Exception {
        mockMvc.perform(post("/api/v1/admin/matches/1/analysis").with(user("admin").roles("ADMIN")).with(csrf())).andExpect(status().isCreated());

        verify(analysisService).createAnalysis(1L);
    }

    @Test
    void admin_shouldBeAllowedToRegenerateAnalysis() throws Exception {
        mockMvc.perform(post("/api/v1/admin/matches/1/analysis/regenerate").with(user("admin").roles("ADMIN")).with(csrf())).andExpect(status().isCreated());

        verify(analysisService).regenerateAnalysis(1L);
    }

    @Test
    void adminRequest_shouldBeRejectedWhenCsrfTokenIsMissing() throws Exception {
        mockMvc.perform(post("/api/v1/admin/matches/1/analysis").with(user("admin").roles("ADMIN"))).andExpect(status().isForbidden());

        verifyNoInteractions(analysisService);
    }

    @Test
    void competitionDetail_shouldBePublicAndReturnAllSeasonFields() throws Exception {
        when(competitionService.getDetail(7L)).thenReturn(new CompetitionDetailResponse(
                7L,
                "Example League",
                "DOMESTIC_LEAGUE",
                "ENG",
                true,
                List.of(
                        new CompetitionSeasonDetailResponse(
                                72L,
                                "2026/2027",
                                LocalDate.of(2026, 8, 1),
                                LocalDate.of(2027, 5, 31),
                                false
                        ),
                        new CompetitionSeasonDetailResponse(
                                71L,
                                "2025/2026",
                                LocalDate.of(2025, 8, 1),
                                LocalDate.of(2026, 5, 31),
                                true
                        )
                )
        ));

        mockMvc.perform(get("/api/v1/competitions/7"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.id").value(7))
                .andExpect(jsonPath("$.data.name").value("Example League"))
                .andExpect(jsonPath("$.data.type").value("DOMESTIC_LEAGUE"))
                .andExpect(jsonPath("$.data.countryCode").value("ENG"))
                .andExpect(jsonPath("$.data.freeTierAvailable").value(true))
                .andExpect(jsonPath("$.data.seasons.length()").value(2))
                .andExpect(jsonPath("$.data.seasons[0].season").value("2026/2027"))
                .andExpect(jsonPath("$.data.seasons[0].startDate").value("2026-08-01"))
                .andExpect(jsonPath("$.data.seasons[0].endDate").value("2027-05-31"))
                .andExpect(jsonPath("$.data.seasons[0].syncEnabled").value(false))
                .andExpect(jsonPath("$.data.seasons[1].season").value("2025/2026"));

        verify(competitionService).getDetail(7L);
    }

    @Test
    void competitionDetail_shouldReturn404WhenCompetitionDoesNotExist() throws Exception {
        when(competitionService.getDetail(404L))
                .thenThrow(new ResourceNotFoundException("Competition not found with id: 404"));

        mockMvc.perform(get("/api/v1/competitions/404"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.success").value(false));
    }

    @Test
    void competitionDetail_shouldReturn400ForMalformedId() throws Exception {
        mockMvc.perform(get("/api/v1/competitions/not-a-long"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.success").value(false));

        verifyNoInteractions(competitionService);
    }

    @Test
    void competitionSeasonsEndpoint_shouldRemainPublicAndUnchanged() throws Exception {
        when(competitionSeasonService.listCatalog(anyString())).thenReturn(List.of(
                new CompetitionSeasonOption(
                        15L,
                        7L,
                        "Example League",
                        "ENG",
                        "2026/2027",
                        true,
                        false
                )
        ));

        mockMvc.perform(get("/api/v1/competitions/seasons"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data[0].competitionName").value("Example League"))
                .andExpect(jsonPath("$.data[0].season").value("2026/2027"))
                .andExpect(jsonPath("$.data[0].syncEnabled").value(false));
    }

    @Test
    void guest_shouldAccessHomeSuccessfullyWithoutGeneratingAnalysis() throws Exception {
        // Arrange
        MatchListResponse match = new MatchListResponse(
                1L,
                "Arsenal",
                "Chelsea",
                OffsetDateTime.of(
                        2026, 11, 10, 20, 0, 0, 0,
                        ZoneOffset.ofHours(7)
                ),
                true,
                "FINISHED",
                2,
                1,
                "FRESH",
                OffsetDateTime.ofInstant(
                        Instant.parse("2026-11-10T04:00:00Z"),
                        ZoneOffset.UTC
                ),
                "Premier League",
                "2026/2027"
        );

        when(matchService.getHomeMatches(null, null, UserTimezoneResolver.GUEST_TIMEZONE))
                .thenReturn(new MatchService.HomeMatchLists(List.of(match), List.of(match)));
        when(competitionSeasonService.listSyncEnabledCatalog(anyString()))
                .thenReturn(List.of());

        // Act & Assert
        mockMvc.perform(get("/api/v1/home"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.fixtures.status").value("SUCCESS"))
                .andExpect(jsonPath("$.data.fixtures.items.length()").value(1))
                .andExpect(jsonPath("$.data.fixtures.items[0].homeTeam").value("Arsenal"))
                .andExpect(jsonPath("$.data.live.status").value("UNAVAILABLE"))
                .andExpect(jsonPath("$.data.today.status").value("EMPTY"))
                .andExpect(jsonPath("$.data.featured.global.status").value("EMPTY"))
                .andExpect(jsonPath("$.data.upcoming.status").value("EMPTY"))
                .andExpect(jsonPath("$.data.recentResults.status").exists())
                .andExpect(jsonPath("$.data.following.status").value("UNAVAILABLE"))
                .andExpect(jsonPath("$.data.analysis").doesNotExist());

        verify(matchService).getHomeMatches(null, null, UserTimezoneResolver.GUEST_TIMEZONE);
        verifyNoInteractions(analysisService);
        verifyNoMoreInteractions(matchService);
    }

    @Test
    void homeApi_shouldPassBothCompetitionFiltersToHomeService() throws Exception {
        when(matchService.getHomeMatches(12L, 34L, UserTimezoneResolver.GUEST_TIMEZONE))
                .thenReturn(new MatchService.HomeMatchLists(List.of(), List.of()));

        mockMvc.perform(get("/api/v1/home")
                        .param("competitionSeasonId", "12")
                        .param("competitionId", "34"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.fixtures.status").value("EMPTY"));

        verify(matchService).getHomeMatches(12L, 34L, UserTimezoneResolver.GUEST_TIMEZONE);
    }

    @Test
    void homeApi_shouldRejectMalformedCompetitionId() throws Exception {
        mockMvc.perform(get("/api/v1/home").param("competitionId", "not-a-number"))
                .andExpect(status().isBadRequest());
    }
}