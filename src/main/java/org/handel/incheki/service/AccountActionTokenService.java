package org.handel.incheki.service;

import org.handel.incheki.enums.AccountActionPurpose;
import org.handel.incheki.model.Usuario;

public interface AccountActionTokenService {
    void issue(Usuario usuario, AccountActionPurpose purpose);

    Usuario consume(String rawToken, AccountActionPurpose purpose);
}
