package org.handel.incheki.service;

import org.handel.incheki.dtos.response.PedidoResponse;

import java.util.List;

public interface PedidoService {
    PedidoResponse confirmar(Long clienteId, String confirmacionKey);
    PedidoResponse findById(Long clienteId, Long pedidoId);
    List<PedidoResponse> findByCliente(Long clienteId);
    PedidoResponse cancelar(Long clienteId, Long pedidoId);
}
