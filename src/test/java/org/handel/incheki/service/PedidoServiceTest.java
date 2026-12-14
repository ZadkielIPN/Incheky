package org.handel.incheki.service;

import org.handel.incheki.dtos.response.PedidoResponse;
import org.handel.incheki.enums.EstadoPedido;
import org.handel.incheki.model.Cliente;
import org.handel.incheki.model.DetalleCarrito;
import org.handel.incheki.model.Carrito;
import org.handel.incheki.model.Producto;
import org.handel.incheki.model.ReservaStock;
import org.handel.incheki.model.Sucursal;
import org.handel.incheki.model.Pedido;
import org.handel.incheki.repository.*;
import org.handel.incheki.service.impl.PedidoServiceImpl;
import org.junit.jupiter.api.Test;

import java.util.Optional;
import java.util.ArrayList;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.*;

class PedidoServiceTest {
    @Test
    void confirmacionReutilizaPedidoExistentePorClave() {
        ClienteRepository clienteRepository = mock(ClienteRepository.class);
        CarritoRepository carritoRepository = mock(CarritoRepository.class);
        ProductoRepository productoRepository = mock(ProductoRepository.class);
        PedidoRepository pedidoRepository = mock(PedidoRepository.class);
        ReservaStockRepository reservaRepository = mock(ReservaStockRepository.class);
        TransicionPedidoRepository transicionRepository = mock(TransicionPedidoRepository.class);
        SucursalRepository sucursalRepository = mock(SucursalRepository.class);

        Pedido pedido = Pedido.builder()
                .id(77L)
                .estado(EstadoPedido.PENDIENTE_PAGO)
                .confirmacionKey("clave-1")
                .build();
        org.handel.incheki.model.Cliente cliente =
                new org.handel.incheki.model.Cliente();
        cliente.setId(12L);
        pedido.setCliente(cliente);
        pedido.setSucursal(new org.handel.incheki.model.Sucursal());
        pedido.getSucursal().setId(1L);
        when(pedidoRepository.findByClienteIdAndConfirmacionKey(12L, "clave-1"))
                .thenReturn(Optional.of(pedido));

        PedidoServiceImpl service = new PedidoServiceImpl(
                clienteRepository,
                carritoRepository,
                productoRepository,
                pedidoRepository,
                reservaRepository,
                transicionRepository,
                sucursalRepository);

        PedidoResponse response = service.confirmar(12L, "clave-1");

        assertEquals(77L, response.getId());
        verifyNoInteractions(clienteRepository, carritoRepository, productoRepository);
    }

    @Test
    void cancelacionRestituyeStockYMarcaReservaLiberada() {
        ClienteRepository clienteRepository = mock(ClienteRepository.class);
        CarritoRepository carritoRepository = mock(CarritoRepository.class);
        ProductoRepository productoRepository = mock(ProductoRepository.class);
        PedidoRepository pedidoRepository = mock(PedidoRepository.class);
        ReservaStockRepository reservaRepository = mock(ReservaStockRepository.class);
        TransicionPedidoRepository transicionRepository = mock(TransicionPedidoRepository.class);
        SucursalRepository sucursalRepository = mock(SucursalRepository.class);

        Cliente cliente = new Cliente();
        cliente.setId(12L);
        Sucursal sucursal = new Sucursal();
        sucursal.setId(1L);
        Pedido pedido = Pedido.builder()
                .id(77L)
                .cliente(cliente)
                .sucursal(sucursal)
                .estado(EstadoPedido.PENDIENTE_PAGO)
                .detalles(new ArrayList<>())
                .build();
        Producto producto = new Producto();
        producto.setId(5L);
        producto.setNombre("Producto");
        producto.setStock(4);
        ReservaStock reserva = ReservaStock.builder()
                .pedido(pedido)
                .producto(producto)
                .cantidad(3)
                .liberada(false)
                .build();

        when(pedidoRepository.findByIdForUpdate(77L)).thenReturn(Optional.of(pedido));
        when(reservaRepository.findByPedidoIdAndLiberadaFalse(77L))
                .thenReturn(java.util.List.of(reserva));
        when(productoRepository.findByIdForUpdate(5L)).thenReturn(Optional.of(producto));

        PedidoServiceImpl service = new PedidoServiceImpl(
                clienteRepository, carritoRepository, productoRepository, pedidoRepository,
                reservaRepository, transicionRepository, sucursalRepository);

        PedidoResponse response = service.cancelar(12L, 77L);

        assertEquals(EstadoPedido.CANCELADO, response.getEstado());
        assertEquals(7, producto.getStock());
        assertEquals(true, reserva.isLiberada());
        verify(productoRepository).save(producto);
        verify(reservaRepository).save(reserva);
    }

    @Test
    void confirmacionRechazaStockInsuficienteSinCrearPedido() {
        ClienteRepository clienteRepository = mock(ClienteRepository.class);
        CarritoRepository carritoRepository = mock(CarritoRepository.class);
        ProductoRepository productoRepository = mock(ProductoRepository.class);
        PedidoRepository pedidoRepository = mock(PedidoRepository.class);
        ReservaStockRepository reservaRepository = mock(ReservaStockRepository.class);
        TransicionPedidoRepository transicionRepository = mock(TransicionPedidoRepository.class);
        SucursalRepository sucursalRepository = mock(SucursalRepository.class);

        Cliente cliente = new Cliente();
        cliente.setId(12L);
        cliente.setActivo(true);
        cliente.setEmailVerificado(true);
        Sucursal sucursal = new Sucursal();
        sucursal.setId(1L);
        sucursal.setActiva(true);
        cliente.setSucursal(sucursal);

        Producto producto = new Producto();
        producto.setId(5L);
        producto.setNombre("Producto");
        producto.setActivo(true);
        producto.setStock(2);

        DetalleCarrito detalle = DetalleCarrito.builder()
                .producto(producto)
                .cantidad(3)
                .build();
        Carrito carrito = Carrito.builder()
                .cliente(cliente)
                .detalles(new ArrayList<>(java.util.List.of(detalle)))
                .build();

        when(pedidoRepository.findByClienteIdAndConfirmacionKey(12L, "clave-2"))
                .thenReturn(Optional.empty());
        when(clienteRepository.findById(12L)).thenReturn(Optional.of(cliente));
        when(carritoRepository.findByClienteIdForUpdate(12L)).thenReturn(Optional.of(carrito));
        when(sucursalRepository.findByIdAndActivaTrue(1L)).thenReturn(Optional.of(sucursal));
        when(productoRepository.findByIdForUpdate(5L)).thenReturn(Optional.of(producto));

        PedidoServiceImpl service = new PedidoServiceImpl(
                clienteRepository, carritoRepository, productoRepository, pedidoRepository,
                reservaRepository, transicionRepository, sucursalRepository);

        assertThrows(
                IllegalArgumentException.class,
                () -> service.confirmar(12L, "clave-2"));

        verify(pedidoRepository, atLeastOnce()).save(any(Pedido.class));
        verify(reservaRepository, never()).save(any());
        verify(productoRepository, never()).save(any());
    }
}
