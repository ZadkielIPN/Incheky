package org.handel.incheki.config;

import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Configuration;

@Getter
@Setter
@Configuration
@ConfigurationProperties(prefix = "security.refresh-cookie")
public class RefreshCookieProperties {
    private String name = "incheky_refresh";
    private boolean secure;
    private String sameSite = "lax";
}
