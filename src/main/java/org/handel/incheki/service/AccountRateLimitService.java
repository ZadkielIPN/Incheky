package org.handel.incheki.service;

import java.time.Duration;

public interface AccountRateLimitService {
    void assertAllowed(String action, String subject, String clientIp, int limit, Duration window);

    void consume(String action, String subject, String clientIp, int limit, Duration window);

    void recordFailure(String action, String subject, String clientIp, int limit, Duration window);
}
