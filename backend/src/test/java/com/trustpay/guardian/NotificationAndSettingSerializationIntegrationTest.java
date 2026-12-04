package com.trustpay.guardian;

import com.trustpay.guardian.notification.Notification;
import com.trustpay.guardian.notification.NotificationRepository;
import com.trustpay.guardian.notification.NotificationType;
import com.trustpay.guardian.security.JwtService;
import com.trustpay.guardian.security.UserPrincipal;
import com.trustpay.guardian.settings.SystemSetting;
import com.trustpay.guardian.settings.SystemSettingRepository;
import com.trustpay.guardian.user.Role;
import com.trustpay.guardian.user.User;
import com.trustpay.guardian.user.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Verifies that endpoints returning notifications and system settings serialize cleanly
 * outside a Hibernate session (open-in-view=false) without LazyInitializationException
 * or leaking lazy User entity properties.
 */
@SpringBootTest
@ActiveProfiles("test")
class NotificationAndSettingSerializationIntegrationTest {

    @Autowired
    private WebApplicationContext context;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private NotificationRepository notificationRepository;

    @Autowired
    private SystemSettingRepository systemSettingRepository;

    @Autowired
    private JwtService jwtService;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders
                .webAppContextSetup(context)
                .apply(springSecurity())
                .build();
    }

    @Test
    @DisplayName("GET /notifications serializes cleanly outside transaction without User proxy leak")
    void notificationsSerializeWithoutOpenSession() throws Exception {
        String email = "serial.notify." + System.nanoTime() + "@test.com";
        User customer = userRepository.save(new User("Serial Notify", email, "9188887777", "hash", Role.CUSTOMER));
        notificationRepository.save(new Notification(customer, NotificationType.ACCOUNT_CREATED, "Welcome", "Demo ready"));

        String token = "Bearer " + jwtService.generateAccessToken(UserPrincipal.create(customer));

        mockMvc.perform(get("/api/v1/notifications")
                        .header("Authorization", token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[0].title").value("Welcome"))
                .andExpect(jsonPath("$.data[0].user").doesNotExist());
    }

    @Test
    @DisplayName("PUT and GET /admin/settings serialize cleanly outside transaction even with updatedBy populated")
    void settingsSerializeWithUpdatedByWithoutOpenSession() throws Exception {
        String email = "serial.admin." + System.nanoTime() + "@test.com";
        User admin = userRepository.save(new User("Serial Admin", email, "9188886666", "hash", Role.ADMIN));
        String adminToken = "Bearer " + jwtService.generateAccessToken(UserPrincipal.create(admin));

        SystemSetting setting = systemSettingRepository.findBySettingKey("REVIEW_THRESHOLD").orElseThrow();
        String originalValue = setting.getSettingValue();

        try {
            mockMvc.perform(put("/api/v1/admin/settings/" + setting.getId())
                            .header("Authorization", adminToken)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("{\"settingValue\":\"45\",\"description\":\"Serialization check\"}"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.data.settingValue").value("45"))
                    .andExpect(jsonPath("$.data.updatedBy").doesNotExist());

            mockMvc.perform(get("/api/v1/admin/settings")
                            .header("Authorization", adminToken))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.data[0].settingKey").exists())
                    .andExpect(jsonPath("$.data[0].updatedBy").doesNotExist());
        } finally {
            mockMvc.perform(put("/api/v1/admin/settings/" + setting.getId())
                    .header("Authorization", adminToken)
                    .contentType(MediaType.APPLICATION_JSON)
                    .content("{\"settingValue\":\"" + originalValue + "\",\"description\":\"" + setting.getDescription() + "\"}"));
        }
    }
}

