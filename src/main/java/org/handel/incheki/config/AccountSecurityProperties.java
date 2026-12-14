package org.handel.incheki.config;

import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Configuration;

@Getter
@Setter
@Configuration
@ConfigurationProperties(prefix = "security.account")
public class AccountSecurityProperties {
    private String frontendBaseUrl = "http://localhost:4200";
    private long verificationTokenHours = 24;
    private long passwordResetTokenMinutes = 30;
    private int loginAttempts = 5;
    private int loginAttemptsPerIp = 20;
    private int registrationAttempts = 5;
    private int passwordResetRequests = 3;
    private int passwordResetRequestsPerIp = 10;
    private int verificationRequests = 3;
    private int verificationRequestsPerIp = 10;
    private long tokenCleanupMs = 86400000;
}
