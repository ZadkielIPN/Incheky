package org.handel.incheki.service.impl;

import lombok.RequiredArgsConstructor;
import org.handel.incheki.dtos.request.CarritoItemRequest;
import org.handel.incheki.dtos.response.CarritoResponse;
import org.handel.incheki.dtos.response.DetalleCarritoResponse;
import org.handel.incheki.exceptions.ResourcesNotFoundException;
import org.handel.incheki.model.Carrito;
import org.handel.incheki.model.Cliente;
import org.handel.incheki.model.DetalleCarrito;
import org.handel.incheki.model.Producto;
import org.handel.incheki.model.Promocion;
import org.handel.incheki.repository.CarritoRepository;
import org.handel.incheki.repository.ClienteRepository;
import org.handel.incheki.repository.ProductoRepository;
import org.handel.incheki.service.CarritoService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

@Service
@RequiredArgsConstructor
public class CarritoServiceImpl implements CarritoService {
    private final CarritoRepository carritoRepository;
    private final ClienteRepository clienteRepository;
    private final ProductoRepository productoRepository;

    @Override
    @Transactional
    public CarritoResponse get(Long clienteId) {
        Carrito carrito = findOrCreateView(clienteId);
        return toResponse(carrito);
    }

    @Override
    @Transactional
    public CarritoResponse addItem(Long clienteId, CarritoItemRequest request) {
        Carrito carrito = findOrCreateMutable(clienteId);
        Producto producto = getSelectableProduct(request.getProductoId(), request.getCantidad());
        DetalleCarrito existente = carrito.getDetalles().stream()
                .filter(d -> d.getProducto().getId().equals(producto.getId()))
                .findFirst()
                .orElse(null);
        if (existente != null) {
            throw new org.springframework.web.server.ResponseStatusException(
                    org.springframework.http.HttpStatus.CONFLICT,
                    "El producto ya existe en el carrito.");
        }
        carrito.addDetalle(DetalleCarrito.builder()
                .producto(producto)
                .cantidad(request.getCantidad())
                .build());
        carrito.setFechaActualizacion(now());
        carritoRepository.save(carrito);
        return toResponse(carrito);
    }

    @Override
    @Transactional
    public CarritoResponse setQuantity(Long clienteId, Long productoId, int cantidad) {
        if (cantidad < 1) {
            throw new IllegalArgumentException("La cantidad debe ser mayor a cero.");
        }
        Carrito carrito = findOrCreateMutable(clienteId);
        DetalleCarrito detalle = carrito.getDetalles().stream()
                .filter(d -> d.getProducto().getId().equals(productoId))
                .findFirst()
                .orElseThrow(() -> new ResourcesNotFoundException("El producto no está en el carrito."));
        getSelectableProduct(productoId, cantidad);
        detalle.setCantidad(cantidad);
        carrito.setFechaActualizacion(now());
        carritoRepository.save(carrito);
        return toResponse(carrito);
    }

    @Override
    @Transactional
    public CarritoResponse removeItem(Long clienteId, Long productoId) {
        Carrito carrito = findOrCreateMutable(clienteId);
        boolean removed = carrito.getDetalles().removeIf(
                d -> d.getProducto().getId().equals(productoId));
        if (!removed) {
            throw new ResourcesNotFoundException("El producto no está en el carrito.");
        }
        carrito.setFechaActualizacion(now());
        carritoRepository.save(carrito);
        return toResponse(carrito);
    }

    @Override
    @Transactional
    public void clear(Long clienteId) {
        Carrito carrito = findOrCreateMutable(clienteId);
        carrito.getDetalles().clear();
        carrito.setFechaActualizacion(now());
        carritoRepository.save(carrito);
    }

    private Carrito findOrCreateView(Long clienteId) {
        return carritoRepository.findByClienteId(clienteId).orElseGet(() -> create(clienteId));
    }

    private Carrito findOrCreateMutable(Long clienteId) {
        return carritoRepository.findByClienteIdForUpdate(clienteId).orElseGet(() -> create(clienteId));
    }

    private Carrito create(Long clienteId) {
        Cliente cliente = clienteRepository.findById(clienteId)
                .filter(Cliente::isActivo)
                .filter(Cliente::isEmailVerificado)
                .orElseThrow(() -> new ResourcesNotFoundException("Cliente no encontrado o no disponible."));
        Carrito carrito = Carrito.builder()
                .cliente(cliente)
                .fechaActualizacion(now())
                .detalles(new ArrayList<>())
                .build();
        return carritoRepository.save(carrito);
    }

    private Producto getSelectableProduct(Long productoId, int cantidad) {
        Producto producto = productoRepository.findByIdForUpdate(productoId)
                .orElseThrow(() -> new ResourcesNotFoundException("Producto no encontrado."));
        if (!producto.isActivo()) {
            throw new IllegalArgumentException("El producto está inactivo.");
        }
        if (producto.getStock() < cantidad) {
            throw new IllegalArgumentException("Stock insuficiente para " + producto.getNombre() + ".");
        }
        return producto;
    }

    private CarritoResponse toResponse(Carrito carrito) {
        BigDecimal subtotal = BigDecimal.ZERO;
        List<DetalleCarritoResponse> detalles = new ArrayList<>();
        for (DetalleCarrito detalle : carrito.getDetalles()) {
            Producto producto = detalle.getProducto();
            Promocion promocion = getPromocionActiva(producto);
            BigDecimal base = producto.getPrecio().multiply(BigDecimal.valueOf(detalle.getCantidad()));
            BigDecimal descuento = promocion == null
                    ? BigDecimal.ZERO
                    : base.multiply(promocion.getPorcentajeDescuento())
                            .divide(BigDecimal.valueOf(100), 2, RoundingMode.HALF_UP);
            BigDecimal total = base.subtract(descuento).setScale(2, RoundingMode.HALF_UP);
            subtotal = subtotal.add(total);
            detalles.add(DetalleCarritoResponse.builder()
                    .productoId(producto.getId())
                    .productoNombre(producto.getNombre())
                    .cantidad(detalle.getCantidad())
                    .precioUnitario(producto.getPrecio())
                    .total(total)
                    .build());
        }
        subtotal = subtotal.setScale(2, RoundingMode.HALF_UP);
        return CarritoResponse.builder()
                .id(carrito.getId())
                .clienteId(carrito.getCliente().getId())
                .fechaActualizacion(carrito.getFechaActualizacion())
                .detalles(detalles)
                .subtotal(subtotal)
                .total(subtotal)
                .build();
    }

    private Promocion getPromocionActiva(Producto producto) {
        LocalDate hoy = LocalDate.now(ZoneId.of("America/Mexico_City"));
        return producto.getPromociones().stream()
                .filter(p -> p.isActiva()
                        && !p.getFechaInicio().isAfter(hoy)
                        && (p.getFechaFin() == null || !p.getFechaFin().isBefore(hoy)))
                .max(Comparator.comparing(Promocion::getPorcentajeDescuento))
                .orElse(null);
    }

    private LocalDateTime now() {
        return LocalDateTime.now(ZoneId.of("America/Mexico_City"));
    }
}
