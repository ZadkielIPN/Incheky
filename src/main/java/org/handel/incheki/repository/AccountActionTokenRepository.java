package org.handel.incheki.repository;

import jakarta.persistence.LockModeType;
import org.handel.incheki.enums.AccountActionPurpose;
import org.handel.incheki.model.AccountActionToken;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.Instant;
import java.util.Optional;

@Repository
public interface AccountActionTokenRepository extends JpaRepository<AccountActionToken, Long> {

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select t from AccountActionToken t where t.tokenHash = :tokenHash")
    Optional<AccountActionToken> findByTokenHashForUpdate(@Param("tokenHash") String tokenHash);

    @Modifying
    @Query("""
            update AccountActionToken t
               set t.revokedAt = :now
             where t.usuario.id = :usuarioId
               and t.purpose = :purpose
               and t.consumedAt is null
               and t.revokedAt is null
            """)
    int revokeUnusedForUser(@Param("usuarioId") Long usuarioId,
                            @Param("purpose") AccountActionPurpose purpose,
                            @Param("now") Instant now);

    @Modifying
    @Query("delete from AccountActionToken t where t.expiresAt < :cutoff")
    int deleteExpiredBefore(@Param("cutoff") Instant cutoff);
}
