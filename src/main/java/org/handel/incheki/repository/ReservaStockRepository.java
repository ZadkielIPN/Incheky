package org.handel.incheki.repository;

import org.handel.incheki.model.ReservaStock;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ReservaStockRepository extends JpaRepository<ReservaStock, Long> {
    List<ReservaStock> findByPedidoIdAndLiberadaFalse(Long pedidoId);
}
