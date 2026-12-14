package org.handel.incheki.service.impl;

import lombok.RequiredArgsConstructor;
import org.handel.incheki.dtos.UsuarioSession;
import org.handel.incheki.dtos.request.DetalleVentaRequest;
import org.handel.incheki.dtos.request.VentaRequest;
import org.handel.incheki.dtos.response.VentaResponse;
import org.handel.incheki.enums.MetodoPago;
import org.handel.incheki.enums.Rol;
import org.handel.incheki.exceptions.ResourcesNotFoundException;
import org.handel.incheki.mappers.VentaMapper;
import org.handel.incheki.model.*;
import org.handel.incheki.repository.CajeroRepository;
import org.handel.incheki.repository.ClienteRepository;
import org.handel.incheki.repository.ProductoRepository;
import org.handel.incheki.repository.VentaRepository;
import org.handel.incheki.service.VentaService;
import org.handel.incheki.service.InventoryWriteService;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;

@Service
@RequiredArgsConstructor
public class VentaServiceImpl implements VentaService {
    private final VentaRepository ventaRepository;
    private final VentaMapper ventaMapper;
    private final CajeroRepository cajeroRepository;
    private final ClienteRepository clienteRepository;
    private final ProductoRepository productoRepository;
    private final InventoryWriteService inventoryWriteService;

    @Override
    @Transactional
    public VentaResponse create(VentaRequest request) {
        Venta venta = ventaMapper.toEntity(request);

        ventaRepository.save(venta);
        return ventaMapper.toResponse(venta);
    }

    @Override
    @Transactional
    public VentaResponse create(VentaRequest request, UsuarioSession sessionUser) {
        validateUser(request);

        Cajero cajero = getCajero(request, sessionUser);
        Cliente cliente = getCliente(request.getClienteId());

        validarProductosUnicos(request);

        Venta venta = ventaMapper.toEntity(request);
        venta.setCajero(cajero);
        venta.setCliente(cliente);
        venta.setTotal(BigDecimal.ZERO);
        venta.setDescuento(BigDecimal.ZERO);

        BigDecimal subtotalConPromociones = procesarDetallesVenta(venta);

        calcularTotalesYLealtad(venta, cliente, request.getPuntosUtilizados(), subtotalConPromociones);

        registrarEfectivo(venta, request.getEfectivoRecibido());

        ventaRepository.save(venta);
        return ventaMapper.toResponse(venta);
    }

    @Override
    @Transactional(readOnly = true)
    public VentaResponse findById(Long id) {
        Venta venta = findVentaById(id);

        return ventaMapper.toResponse(venta);
    }

    @Override
    @Transactional(readOnly = true)
    public Page<VentaResponse> findAll(Pageable pageable) {
        return ventaRepository.findAll(pageable)
                .map(ventaMapper::toResponse);
    }

    @Override
    @Transactional(readOnly = true)
    public Page<VentaResponse> findAll(String query, Pageable pageable) {
        return ventaRepository.search(query.trim(), pageable)
                .map(ventaMapper::toResponse);
    }

    @Override
    @Transactional(readOnly = true)
    public Page<VentaResponse> findByClienteId(Long clienteId, Pageable pageable) {
        return ventaRepository.findByClienteId(clienteId, pageable)
                .map(ventaMapper::toResponse);
    }

    @Override
    @Transactional
    public VentaResponse update(Long id, VentaRequest request) {
        Venta venta = findVentaById(id);

        ventaMapper.update(request, venta);

        ventaRepository.save(venta);
        return ventaMapper.toResponse(venta);
    }

    @Override
    @Transactional
    public void delete(Long id) {
        throw new ResponseStatusException(
                HttpStatus.METHOD_NOT_ALLOWED,
                "Las ventas registradas no se pueden eliminar.");
    }

    private void validateUser(VentaRequest request) {
        if (request.getDetalles() == null || request.getDetalles().isEmpty()) {
            throw new IllegalArgumentException("La venta debe incluir al menos un producto.");
        }
        if (request.getClienteId() == null) {
            throw new IllegalArgumentException("Debes seleccionar un cliente.");
        }
    }

    private Cajero getCajero(VentaRequest request, UsuarioSession sessionUser) {
        Long cajeroId = sessionUser.getRol() == Rol.CAJERO ? sessionUser.getId() : request.getCajeroId();
        if (cajeroId == null) {
            throw new IllegalArgumentException("Debes seleccionar un cajero.");
        }
        return cajeroRepository.findById(cajeroId)
                .filter(Cajero::isActivo)
                .orElseThrow(() -> new ResourcesNotFoundException("Cajero no encontrado o inactivo."));
    }

    private Cliente getCliente(Long clienteId) {
        return clienteRepository.findById(clienteId)
                .filter(Cliente::isActivo)
                .orElseThrow(() -> new ResourcesNotFoundException("Cliente no encontrado o inactivo."));
    }

    private void validarProductosUnicos(VentaRequest request) {
        boolean hayDuplicados = new HashSet<>(request.getDetalles().stream()
                .map(DetalleVentaRequest::getProductoId)
                .toList()).size() != request.getDetalles().size();

        if (hayDuplicados) {
            throw new IllegalArgumentException("No puedes agregar el mismo producto más de una vez.");
        }
    }

    private BigDecimal procesarDetallesVenta(Venta venta) {
        BigDecimal subtotalConPromociones = BigDecimal.ZERO;
        List<DetalleVenta> detallesProcesados = new ArrayList<>();

        for (DetalleVenta detalle : venta.getDetalles()) {
            Producto producto = productoRepository.findById(detalle.getProducto().getId())
                    .orElseThrow(() -> new ResourcesNotFoundException("Producto no encontrado."));

            if (!producto.isActivo()) {
                throw new IllegalArgumentException("El producto " + producto.getNombre() + " está inactivo.");
            }
            if (producto.getStock() < detalle.getCantidad()) {
                throw new IllegalArgumentException("Stock insuficiente para " + producto.getNombre() + ".");
            }
            if (producto.getCostoPromedio() == null) {
                throw new ResponseStatusException(HttpStatus.CONFLICT,
                        "No hay costo histórico confiable para " + producto.getNombre() + ". Revisa su historial de abastecimientos.");
            }

            BigDecimal subtotal = producto.getPrecio().multiply(BigDecimal.valueOf(detalle.getCantidad()));

            Promocion promocionActiva = getPromocionesActiva(producto);
            BigDecimal porcentajePromo = promocionActiva != null ? promocionActiva.getPorcentajeDescuento() : BigDecimal.ZERO;

            BigDecimal descuento = subtotal.multiply(porcentajePromo)
                    .divide(BigDecimal.valueOf(100), 2, RoundingMode.HALF_UP);
            BigDecimal totalDetalle = subtotal.subtract(descuento).setScale(2, RoundingMode.HALF_UP);

            Producto productoActualizado = inventoryWriteService.registrarSalida(
                    producto.getId(),
                    detalle.getCantidad(),
                    "VENTA",
                    venta.getId());

            DetalleVenta detalleCalculado = DetalleVenta.builder()
                    .venta(venta)
                    .producto(productoActualizado)
                    .cantidad(detalle.getCantidad())
                    .precioUnitario(producto.getPrecio())
                    .costoUnitario(producto.getCostoPromedio().setScale(6, RoundingMode.HALF_UP))
                    .subtotal(subtotal)
                    .descuentoPorcentaje(porcentajePromo)
                    .descuentoImporte(descuento)
                    .impuestoImporte(BigDecimal.ZERO)
                    .total(totalDetalle)
                    .promocion(promocionActiva)
                    .build();

            detallesProcesados.add(detalleCalculado);
            subtotalConPromociones = subtotalConPromociones.add(totalDetalle);
        }

        venta.setDetalles(detallesProcesados);
        venta.setFecha(LocalDateTime.now(ZoneId.of("America/Mexico_City")));
        return subtotalConPromociones;
    }

    private Promocion getPromocionesActiva(Producto producto) {
        return producto.getPromociones().stream()
                .filter(item -> item.isActiva()
                        && !item.getFechaInicio().isAfter(LocalDate.now())
                        && (item.getFechaFin() == null || !item.getFechaFin().isBefore(LocalDate.now())))
                .max(Comparator.comparing(Promocion::getPorcentajeDescuento))
                .orElse(null);
    }

    private void calcularTotalesYLealtad(Venta venta, Cliente cliente, int puntosSolicitadosRequest, BigDecimal subtotalConPromociones) {
        BigDecimal descuentoLealtad = subtotalConPromociones
                .multiply(cliente.getNivelLealtad().getDescuentoPorcentaje())
                .divide(BigDecimal.valueOf(100), 2, RoundingMode.HALF_UP);

        int puntosDisponibles = Math.max(cliente.getPuntos(), 0);
        int puntosSolicitados = Math.max(puntosSolicitadosRequest, 0);

        BigDecimal total = subtotalConPromociones
                .subtract(descuentoLealtad)
                .setScale(2, RoundingMode.HALF_UP);

        int puntosPorSaldo = total.divide(BigDecimal.valueOf(0.50), 0, RoundingMode.FLOOR).intValue();
        int puntosUtilizados = Math.min(puntosSolicitados, Math.min(puntosDisponibles, puntosPorSaldo));

        BigDecimal descuentoPuntos = BigDecimal.valueOf(puntosUtilizados)
                .multiply(BigDecimal.valueOf(0.50))
                .setScale(2, RoundingMode.HALF_UP);

        total = total.subtract(descuentoPuntos).max(BigDecimal.ZERO).setScale(2, RoundingMode.HALF_UP);
        int puntosGanados = total.setScale(0, RoundingMode.FLOOR).intValue() / 10;

        venta.setPuntosUtilizados(puntosUtilizados);
        venta.setPuntosGanados(puntosGanados);
        venta.setDescuento(descuentoPuntos.add(descuentoLealtad));
        venta.setTotal(total);

        cliente.setPuntos(puntosDisponibles - puntosUtilizados + puntosGanados);
    }

    /** En pagos en efectivo exige el monto recibido y calcula el cambio; en otros métodos no guarda nada. */
    private void registrarEfectivo(Venta venta, BigDecimal efectivoRecibido) {
        if (venta.getMetodoPago() != MetodoPago.EFECTIVO) {
            venta.setEfectivoRecibido(null);
            venta.setCambio(null);
            return;
        }
        if (efectivoRecibido == null) {
            throw new IllegalArgumentException("Indica el efectivo recibido.");
        }
        BigDecimal recibido = efectivoRecibido.setScale(2, RoundingMode.HALF_UP);
        if (recibido.compareTo(venta.getTotal()) < 0) {
            throw new IllegalArgumentException(
                    "El efectivo recibido ($" + recibido + ") no cubre el total de la venta ($" + venta.getTotal() + ").");
        }
        venta.setEfectivoRecibido(recibido);
        venta.setCambio(recibido.subtract(venta.getTotal()).setScale(2, RoundingMode.HALF_UP));
    }

    private Venta findVentaById(Long id) {
        return ventaRepository.findById(id)
                .orElseThrow(() -> new ResourcesNotFoundException("Venta con id " + id + " no encontrado"));
    }
}
