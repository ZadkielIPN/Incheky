package org.handel.incheki.service.impl;

import org.handel.incheki.enums.AccountActionPurpose;

public record AccountActionEmailRequested(
        String email,
        String name,
        String rawToken,
        AccountActionPurpose purpose
) {
}
