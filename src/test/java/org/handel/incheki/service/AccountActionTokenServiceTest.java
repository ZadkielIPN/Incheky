package org.handel.incheki.service;

import org.handel.incheki.config.AccountSecurityProperties;
import org.handel.incheki.enums.AccountActionPurpose;
import org.handel.incheki.model.AccountActionToken;
import org.handel.incheki.model.Cliente;
import org.handel.incheki.repository.AccountActionTokenRepository;
import org.handel.incheki.service.impl.AccountActionEmailRequested;
import org.handel.incheki.service.impl.AccountActionTokenServiceImpl;
import org.junit.jupiter.api.Test;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.web.server.ResponseStatusException;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.HexFormat;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class AccountActionTokenServiceTest {

    @Test
    void storesOnlyTokenHashAndConsumesLinkOnce() throws Exception {
        AccountActionTokenRepository repository = mock(AccountActionTokenRepository.class);
        ApplicationEventPublisher eventPublisher = mock(ApplicationEventPublisher.class);
        AccountSecurityProperties properties = new AccountSecurityProperties();
        AccountActionTokenServiceImpl service =
                new AccountActionTokenServiceImpl(repository, properties, eventPublisher);
        Cliente cliente = Cliente.builder()
                .id(17L)
                .nombre("Ada")
                .email("ada@example.com")
                .activo(true)
                .build();

        service.issue(cliente, AccountActionPurpose.EMAIL_VERIFICATION);

        var tokenCaptor = org.mockito.ArgumentCaptor.forClass(AccountActionToken.class);
        var eventCaptor = org.mockito.ArgumentCaptor.forClass(AccountActionEmailRequested.class);
        verify(repository).save(tokenCaptor.capture());
        verify(eventPublisher).publishEvent(eventCaptor.capture());
        AccountActionToken persisted = tokenCaptor.getValue();
        String rawToken = eventCaptor.getValue().rawToken();
        String expectedHash = HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256")
                .digest(rawToken.getBytes(StandardCharsets.UTF_8)));

        assertNotEquals(rawToken, persisted.getTokenHash());
        org.junit.jupiter.api.Assertions.assertEquals(expectedHash, persisted.getTokenHash());
        org.junit.jupiter.api.Assertions.assertEquals(64, persisted.getTokenHash().length());
        when(repository.findByTokenHashForUpdate(expectedHash)).thenReturn(Optional.of(persisted));

        assertNotNull(service.consume(rawToken, AccountActionPurpose.EMAIL_VERIFICATION));
        assertNotNull(persisted.getConsumedAt());
        assertThrows(ResponseStatusException.class,
                () -> service.consume(rawToken, AccountActionPurpose.EMAIL_VERIFICATION));
    }
}
