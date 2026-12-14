package org.handel.incheki.service;

import org.handel.incheki.dtos.request.CarritoItemRequest;
import org.handel.incheki.dtos.response.CarritoResponse;

public interface CarritoService {
    CarritoResponse get(Long clienteId);
    CarritoResponse addItem(Long clienteId, CarritoItemRequest request);
    CarritoResponse setQuantity(Long clienteId, Long productoId, int cantidad);
    CarritoResponse removeItem(Long clienteId, Long productoId);
    void clear(Long clienteId);
}
