package org.handel.incheki.repository;

import jakarta.persistence.LockModeType;
import org.handel.incheki.enums.EstadoPedido;
import org.handel.incheki.model.Pedido;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public interface PedidoRepository extends JpaRepository<Pedido, Long> {
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select p from Pedido p where p.id = :pedidoId")
    Optional<Pedido> findByIdForUpdate(@Param("pedidoId") Long pedidoId);

    Optional<Pedido> findByClienteIdAndConfirmacionKey(Long clienteId, String confirmacionKey);

    List<Pedido> findByClienteIdOrderByFechaCreacionDesc(Long clienteId);

    @Query("""
            select p from Pedido p
            where p.estado = :estado and p.expiresAt <= :now
            """)
    List<Pedido> findExpired(
            @Param("estado") EstadoPedido estado,
            @Param("now") LocalDateTime now);
}
