package org.handel.incheki.service;

import org.handel.incheki.dtos.request.ClienteCreateRequest;

public interface AccountLifecycleService {
    void register(ClienteCreateRequest request);

    void requestEmailVerification(String email);

    void verifyEmail(String token);

    void requestPasswordReset(String email);

    void resetPassword(String token, String newPassword);
}
