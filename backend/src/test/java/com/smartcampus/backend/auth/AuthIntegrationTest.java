package com.smartcampus.backend.auth;

import com.smartcampus.backend.academic.entity.Department;
import com.smartcampus.backend.academic.repository.DepartmentRepository;
import com.smartcampus.backend.auth.repository.RevokedTokenRepository;
import com.smartcampus.backend.user.entity.Role;
import com.smartcampus.backend.user.entity.RoleName;
import com.smartcampus.backend.user.entity.User;
import com.smartcampus.backend.user.repository.RoleRepository;
import com.smartcampus.backend.user.repository.UserRepository;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Date;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.options;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@Import(AuthIntegrationTest.RbacTestController.class)
@TestPropertySource(properties = {
        "app.jwt.secret=smart-campus-360-test-only-signing-key-minimum-32-bytes",
        "app.jwt.expiration-ms=3600000",
        "app.cors.allowed-origins=http://localhost:5173,http://127.0.0.1:5173,http://10.37.8.83:5173"
})
class AuthIntegrationTest {

    private static final String TEST_JWT_SECRET =
            "smart-campus-360-test-only-signing-key-minimum-32-bytes";
    private static final String TEST_PASSWORD = "TestUser@12345";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private DepartmentRepository departmentRepository;

    @Autowired
    private RoleRepository roleRepository;

    @Autowired
    private RevokedTokenRepository revokedTokenRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    private final List<Long> createdUserIds = new ArrayList<>();
    private final List<Long> createdDepartmentIds = new ArrayList<>();
    private final List<String> createdRevokedTokenIds = new ArrayList<>();

    @BeforeEach
    void setUp() {
        createdUserIds.clear();
        createdDepartmentIds.clear();
        createdRevokedTokenIds.clear();
    }

    @AfterEach
    void tearDown() {
        for (Long departmentId : createdDepartmentIds) {
            departmentRepository.deleteById(departmentId);
        }
        for (Long userId : createdUserIds) {
            userRepository.deleteById(userId);
        }
        revokedTokenRepository.deleteAll(
                revokedTokenRepository.findAll().stream()
                        .filter(rt -> createdRevokedTokenIds.contains(rt.getTokenId()))
                        .toList()
        );
    }

    @Test
    void actuatorHealthIsPubliclyAccessible() throws Exception {
        mockMvc.perform(get("/actuator/health"))
                .andExpect(status().isOk());
    }

    @Test
    void corsAllowsConfiguredFrontendOriginsAndRequiredHeaders() throws Exception {
        for (String origin : List.of(
                "http://localhost:5173",
                "http://127.0.0.1:5173",
                "http://10.37.8.83:5173"
        )) {
            MvcResult result = mockMvc.perform(options("/api/auth/login")
                            .header(HttpHeaders.ORIGIN, origin)
                            .header(HttpHeaders.ACCESS_CONTROL_REQUEST_METHOD, "POST")
                            .header(HttpHeaders.ACCESS_CONTROL_REQUEST_HEADERS, "Authorization,Content-Type"))
                    .andExpect(status().isOk())
                    .andReturn();

            assertThat(result.getResponse().getHeader(HttpHeaders.ACCESS_CONTROL_ALLOW_ORIGIN)).isEqualTo(origin);
            assertThat(result.getResponse().getHeader(HttpHeaders.ACCESS_CONTROL_ALLOW_METHODS))
                    .contains("GET", "POST", "PUT", "PATCH", "DELETE", "OPTIONS");
            assertThat(result.getResponse().getHeader(HttpHeaders.ACCESS_CONTROL_ALLOW_HEADERS)
                    .toLowerCase(Locale.ROOT)).contains("authorization", "content-type");
            assertThat(result.getResponse().getHeader(HttpHeaders.ACCESS_CONTROL_ALLOW_CREDENTIALS)).isNull();
        }
    }

    @Test
    void corsRejectsUnconfiguredFrontendOrigin() throws Exception {
        MvcResult result = mockMvc.perform(options("/api/auth/login")
                        .header(HttpHeaders.ORIGIN, "http://untrusted.example:5173")
                        .header(HttpHeaders.ACCESS_CONTROL_REQUEST_METHOD, "POST")
                        .header(HttpHeaders.ACCESS_CONTROL_REQUEST_HEADERS, "Authorization,Content-Type"))
                .andExpect(status().isForbidden())
                .andReturn();

        assertThat(result.getResponse().getHeader(HttpHeaders.ACCESS_CONTROL_ALLOW_ORIGIN)).isNull();
    }

    @Test
    void loginSuccessReturnsJwtAndSafeUserProfile() throws Exception {
        User user = provisionTestUser("auth-login-" + UUID.randomUUID() + "@test.smartcampus.edu",
                "Test Student", RoleName.STUDENT);

        MvcResult result = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "email", user.getEmail(),
                                "password", TEST_PASSWORD,
                                "role", RoleName.STUDENT.name()
                        ))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.accessToken").isNotEmpty())
                .andExpect(jsonPath("$.tokenType").value("Bearer"))
                .andExpect(jsonPath("$.user.email").value(user.getEmail()))
                .andExpect(jsonPath("$.user.fullName").value("Test Student"))
                .andExpect(jsonPath("$.user.role").value("STUDENT"))
                .andReturn();

        String body = result.getResponse().getContentAsString();
        assertThat(body).doesNotContain("passwordHash");
        assertThat(body).doesNotContain(TEST_PASSWORD);
    }

    @Test
    void loginWithInvalidPasswordReturns401() throws Exception {
        User user = provisionTestUser("auth-badpass-" + UUID.randomUUID() + "@test.smartcampus.edu",
                "Test Faculty", RoleName.FACULTY);

        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "email", user.getEmail(),
                                "password", "WrongPassword@999",
                                "role", RoleName.FACULTY.name()
                        ))))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value(401))
                .andExpect(jsonPath("$.message").value("Invalid email or password."));
    }

    @Test
    void loginWithCorrectCredentialsAndWrongSelectedRoleReturns401() throws Exception {
        User user = provisionTestUser("auth-rolemismatch-" + UUID.randomUUID() + "@test.smartcampus.edu",
                "Test Student", RoleName.STUDENT);

        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "email", user.getEmail(),
                                "password", TEST_PASSWORD,
                                "role", RoleName.HOD.name()
                        ))))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.message").value(
                        "Selected role does not match this account. Please choose the role assigned to your account."))
                .andExpect(jsonPath("$.accessToken").doesNotExist());
    }

    @Test
    void disabledAccountCannotSignInWithCorrectCredentialsAndRole() throws Exception {
        User user = provisionTestUser("auth-disabled-" + UUID.randomUUID() + "@test.smartcampus.edu",
                "Disabled Student", RoleName.STUDENT);
        user.setEnabled(false);
        userRepository.save(user);

        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "email", user.getEmail(),
                                "password", TEST_PASSWORD,
                                "role", RoleName.STUDENT.name()
                        ))))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.message").value(
                        "Your account is disabled or locked. Please contact an administrator."));
    }

    @Test
    void loginWithUnknownEmailReturns401() throws Exception {
        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "email", "nonexistent-" + UUID.randomUUID() + "@test.smartcampus.edu",
                                "password", TEST_PASSWORD,
                                "role", RoleName.STUDENT.name()
                        ))))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value(401));
    }

    @Test
    void loginWithInvalidBodyReturns400WithFieldErrors() throws Exception {
        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "email", "not-an-email",
                                "password", "123",
                                "role", RoleName.STUDENT.name()
                        ))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.fieldErrors.email").exists())
                .andExpect(jsonPath("$.fieldErrors.password").exists());
    }

    @Test
    void loginRequiresSelectedRole() throws Exception {
        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "email", "test-user@test.smartcampus.edu",
                                "password", TEST_PASSWORD
                        ))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.role").value("Role is required."));
    }

    @Test
    void currentUserWithoutTokenReturns401() throws Exception {
        mockMvc.perform(get("/api/auth/me"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value(401));
    }

    @Test
    void currentUserWithInvalidTokenReturns401() throws Exception {
        mockMvc.perform(get("/api/auth/me")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer invalid.jwt.token"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value(401))
                .andExpect(jsonPath("$.message").value("Invalid authentication token."));
    }

    @Test
    void currentUserWithExpiredTokenReturns401() throws Exception {
        User user = provisionTestUser("auth-expired-" + UUID.randomUUID() + "@test.smartcampus.edu",
                "Expired Token User", RoleName.HOD);

        Instant past = Instant.now().minusSeconds(120);
        String expiredToken = Jwts.builder()
                .id(UUID.randomUUID().toString())
                .subject(user.getEmail())
                .claim("userId", user.getId())
                .claim("role", user.getRole().getName().name())
                .issuedAt(Date.from(past.minusSeconds(60)))
                .expiration(Date.from(past))
                .signWith(Keys.hmacShaKeyFor(TEST_JWT_SECRET.getBytes(StandardCharsets.UTF_8)))
                .compact();

        mockMvc.perform(get("/api/auth/me")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + expiredToken))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value(401))
                .andExpect(jsonPath("$.message").value("Authentication token has expired."));
    }

    @Test
    void currentUserAndLogoutRevocationFlow() throws Exception {
        User user = provisionTestUser("auth-me-" + UUID.randomUUID() + "@test.smartcampus.edu",
                "Test Librarian", RoleName.LIBRARIAN);

        String token = loginAndGetToken(user.getEmail(), TEST_PASSWORD, RoleName.LIBRARIAN);
        String jti = Jwts.parser()
                .verifyWith(Keys.hmacShaKeyFor(TEST_JWT_SECRET.getBytes(StandardCharsets.UTF_8)))
                .build()
                .parseSignedClaims(token)
                .getPayload()
                .getId();
        createdRevokedTokenIds.add(jti);

        mockMvc.perform(get("/api/auth/me")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.email").value(user.getEmail()))
                .andExpect(jsonPath("$.role").value("LIBRARIAN"));

        mockMvc.perform(post("/api/auth/logout")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.message").value("Logged out successfully."));

        mockMvc.perform(get("/api/auth/me")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.message").value("Session has been logged out or token is revoked."));
    }

    @Test
    void roleBasedAuthorizationEnforcedAcrossAllEightRoles() throws Exception {
        Map<RoleName, String> roleEndpoints = Map.of(
                RoleName.SUPER_ADMIN, "/api/test-rbac/super-admin",
                RoleName.COLLEGE_ADMIN, "/api/test-rbac/college-admin",
                RoleName.HOD, "/api/test-rbac/hod",
                RoleName.FACULTY, "/api/test-rbac/faculty",
                RoleName.STUDENT, "/api/test-rbac/student",
                RoleName.LIBRARIAN, "/api/test-rbac/librarian",
                RoleName.ACCOUNTANT, "/api/test-rbac/accountant",
                RoleName.PLACEMENT_OFFICER, "/api/test-rbac/placement-officer"
        );

        for (Map.Entry<RoleName, String> entry : roleEndpoints.entrySet()) {
            RoleName role = entry.getKey();
            String ownEndpoint = entry.getValue();
            RoleName otherRole = role == RoleName.STUDENT ? RoleName.SUPER_ADMIN : RoleName.STUDENT;
            String forbiddenEndpoint = roleEndpoints.get(otherRole);

            User user = provisionTestUser(
                    "rbac-" + role.name().toLowerCase() + "-" + UUID.randomUUID() + "@test.smartcampus.edu",
                    role.name() + " Tester",
                    role
            );
            String token = loginAndGetToken(user.getEmail(), TEST_PASSWORD, role);

            mockMvc.perform(get(ownEndpoint)
                            .header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                    .andExpect(status().isOk());

            mockMvc.perform(get(forbiddenEndpoint)
                            .header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                    .andExpect(status().isForbidden())
                    .andExpect(jsonPath("$.status").value(403));
        }
    }

    @Test
    void collegeAdminDashboardAvailabilityIsRestrictedToCollegeAdmin() throws Exception {
        User superAdmin = provisionTestUser("dashboard-super-" + UUID.randomUUID() + "@test.smartcampus.edu",
                "Dashboard Super Admin", RoleName.SUPER_ADMIN);
        String superAdminToken = loginAndGetToken(superAdmin.getEmail(), TEST_PASSWORD, RoleName.SUPER_ADMIN);

        mockMvc.perform(get("/api/dashboard/college-admin/faculty-availability")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + superAdminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalSlots").exists());

        User collegeAdmin = provisionTestUser("dashboard-college-" + UUID.randomUUID() + "@test.smartcampus.edu",
                "Dashboard College Admin", RoleName.COLLEGE_ADMIN);
        String collegeAdminToken = loginAndGetToken(collegeAdmin.getEmail(), TEST_PASSWORD, RoleName.COLLEGE_ADMIN);

        mockMvc.perform(get("/api/dashboard/college-admin/faculty-availability")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + collegeAdminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalSlots").exists())
                .andExpect(jsonPath("$.availableSlots").exists());

        User hod = provisionTestUser("dashboard-hod-" + UUID.randomUUID() + "@test.smartcampus.edu",
                "Dashboard HOD", RoleName.HOD);
        String hodToken = loginAndGetToken(hod.getEmail(), TEST_PASSWORD, RoleName.HOD);

        mockMvc.perform(get("/api/dashboard/college-admin/faculty-availability")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + hodToken))
                .andExpect(status().isForbidden());
    }

    @Test
    void hodDashboardUsesAssignedDepartmentAndRejectsCrossDepartmentOverrides() throws Exception {
        User hod = provisionTestUser("dashboard-hod-" + UUID.randomUUID() + "@test.smartcampus.edu",
                "Dashboard HOD", RoleName.HOD);
        String suffix = UUID.randomUUID().toString().substring(0, 8);
        Department assignedDepartment = createDepartment("HOD-" + suffix, "Assigned Department", hod);
        Department otherDepartment = createDepartment("OTHER-" + suffix, "Other Department", null);
        String hodToken = loginAndGetToken(hod.getEmail(), TEST_PASSWORD, RoleName.HOD);

        mockMvc.perform(get("/api/dashboard/hod")
                        .param("departmentId", otherDepartment.getId().toString())
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + hodToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.departmentId").value(assignedDepartment.getId()))
                .andExpect(jsonPath("$.departmentCode").value(assignedDepartment.getCode()));

        mockMvc.perform(get("/api/departments/{id}", otherDepartment.getId())
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + hodToken))
                .andExpect(status().isForbidden());

        User collegeAdmin = provisionTestUser("dashboard-admin-" + UUID.randomUUID() + "@test.smartcampus.edu",
                "Dashboard College Admin", RoleName.COLLEGE_ADMIN);
        String adminToken = loginAndGetToken(collegeAdmin.getEmail(), TEST_PASSWORD, RoleName.COLLEGE_ADMIN);
        mockMvc.perform(get("/api/dashboard/hod")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken))
                .andExpect(status().isForbidden());
    }

    private User provisionTestUser(String email, String fullName, RoleName roleName) {
        Role role = roleRepository.findByName(roleName)
                .orElseThrow(() -> new IllegalStateException("Role missing from Flyway seed: " + roleName));

        User saved = userRepository.save(User.builder()
                .fullName(fullName)
                .email(email.toLowerCase())
                .passwordHash(passwordEncoder.encode(TEST_PASSWORD))
                .role(role)
                .enabled(true)
                .accountNonLocked(true)
                .build());
        createdUserIds.add(saved.getId());
        return saved;
    }

    private Department createDepartment(String code, String name, User head) {
        Department department = new Department();
        department.setCode(code);
        department.setName(name + " " + UUID.randomUUID());
        department.setHeadUser(head);
        Department saved = departmentRepository.save(department);
        createdDepartmentIds.add(saved.getId());
        return saved;
    }

    private String loginAndGetToken(String email, String password, RoleName selectedRole) throws Exception {
        Map<String, Object> requestBody = new LinkedHashMap<>();
        requestBody.put("email", email);
        requestBody.put("password", password);
        requestBody.put("role", selectedRole.name());

        MvcResult result = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(requestBody)))
                .andExpect(status().isOk())
                .andReturn();

        JsonNode json = objectMapper.readTree(result.getResponse().getContentAsString());
        assertThat(json.path("user").path("role").asText()).isEqualTo(selectedRole.name());
        return json.get("accessToken").asText();
    }

    @TestConfiguration
    @RestController
    @RequestMapping("/api/test-rbac")
    static class RbacTestController {

        @GetMapping("/super-admin")
        @PreAuthorize("hasRole('SUPER_ADMIN')")
        String superAdmin() {
            return "ok";
        }

        @GetMapping("/college-admin")
        @PreAuthorize("hasRole('COLLEGE_ADMIN')")
        String collegeAdmin() {
            return "ok";
        }

        @GetMapping("/hod")
        @PreAuthorize("hasRole('HOD')")
        String hod() {
            return "ok";
        }

        @GetMapping("/faculty")
        @PreAuthorize("hasRole('FACULTY')")
        String faculty() {
            return "ok";
        }

        @GetMapping("/student")
        @PreAuthorize("hasRole('STUDENT')")
        String student() {
            return "ok";
        }

        @GetMapping("/librarian")
        @PreAuthorize("hasRole('LIBRARIAN')")
        String librarian() {
            return "ok";
        }

        @GetMapping("/accountant")
        @PreAuthorize("hasRole('ACCOUNTANT')")
        String accountant() {
            return "ok";
        }

        @GetMapping("/placement-officer")
        @PreAuthorize("hasRole('PLACEMENT_OFFICER')")
        String placementOfficer() {
            return "ok";
        }
    }
}
