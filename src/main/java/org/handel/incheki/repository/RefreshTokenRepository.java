package org.handel.incheki.repository;

import org.handel.incheki.model.RefreshToken;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.Lock;

import java.time.Instant;
import java.util.Optional;

@Repository
public interface RefreshTokenRepository extends JpaRepository<RefreshToken, Long> {
    Optional<RefreshToken> findByTokenHash(String tokenHash);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select r from RefreshToken r where r.tokenHash = :tokenHash")
    Optional<RefreshToken> findByTokenHashForUpdate(@Param("tokenHash") String tokenHash);

    @Modifying
    @Query("""
            update RefreshToken r
               set r.revoked = true, r.revokedAt = :now
             where r.familyId = :familyId
               and r.revoked = false
            """)
    int revokeFamily(@Param("familyId") String familyId, @Param("now") Instant now);

    @Modifying
    @Query("""
            update RefreshToken r
               set r.revoked = true, r.revokedAt = :now
             where r.usuario.id = :usuarioId
               and r.revoked = false
            """)
    int revokeAllForUser(@Param("usuarioId") Long usuarioId, @Param("now") Instant now);

    @Modifying
    @Query("""
            delete from RefreshToken r
             where r.expiresAt < :cutoff
            """)
    int deleteExpiredBefore(@Param("cutoff") Instant cutoff);
}
