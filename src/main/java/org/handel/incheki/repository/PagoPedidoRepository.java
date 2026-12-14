package org.handel.incheki.repository;

import jakarta.persistence.LockModeType;
import org.handel.incheki.model.PagoPedido;
import org.handel.incheki.enums.EstadoPagoPedido;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface PagoPedidoRepository extends JpaRepository<PagoPedido, Long> {
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select p from PagoPedido p where p.id = :pagoId")
    Optional<PagoPedido> findByIdForUpdate(@Param("pagoId") Long pagoId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<PagoPedido> findFirstByPedidoIdOrderByIdDesc(Long pedidoId);

    Optional<PagoPedido> findByStripePaymentIntentId(String stripePaymentIntentId);

    java.util.List<PagoPedido> findByEstadoOrderByFechaActualizacionAsc(EstadoPagoPedido estado);
}
