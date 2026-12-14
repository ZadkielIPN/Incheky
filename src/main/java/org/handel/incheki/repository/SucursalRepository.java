package org.handel.incheki.repository;

import org.handel.incheki.model.Sucursal;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface SucursalRepository extends JpaRepository<Sucursal, Long> {
    Optional<Sucursal> findByIdAndActivaTrue(Long id);
}
