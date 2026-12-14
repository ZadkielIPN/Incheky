package org.handel.incheki.dtos.response;

import lombok.Builder;
import lombok.Getter;

import java.time.LocalDateTime;

@Getter
@Builder
public class CheckoutSessionResponse {
    private Long pedidoId;
    private String checkoutUrl;
    private LocalDateTime expiresAt;
}
