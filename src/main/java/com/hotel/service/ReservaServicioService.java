package com.hotel.service;

import com.hotel.domain.Reserva;
import com.hotel.domain.ReservaServicio;
import com.hotel.domain.Servicio;
import com.hotel.repository.ReservaRepository;
import com.hotel.repository.ReservaServicioRepository;
import com.hotel.repository.ServicioRepository;
import java.math.BigDecimal;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

// US-10: agregar y quitar servicios extra de una reserva.
// Cada vez que se agrega o quita un servicio, se actualiza el total de la reserva.
@Service
@RequiredArgsConstructor
public class ReservaServicioService {

    private final ReservaServicioRepository reservaServicioRepository;
    private final ReservaRepository reservaRepository;
    private final ServicioRepository servicioRepository;
    private final PagoService pagoService;

    @Transactional(readOnly = true)
    public List<ReservaServicio> getServicios(Integer idReserva) {
        return reservaServicioRepository.findByReservaIdReserva(idReserva);
    }

    @Transactional(readOnly = true)
    public java.util.Optional<ReservaServicio> getReservaServicio(Integer idReservaServicio) {
        return reservaServicioRepository.findById(idReservaServicio);
    }

    // Suma de los subtotales de los servicios
    public BigDecimal getTotalServicios(List<ReservaServicio> servicios) {
        return servicios.stream()
                .map(ReservaServicio::getSubtotal)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    @Transactional
    public void agregar(Integer idReserva, Integer idServicio, int cantidad) {

        Reserva reserva = reservaRepository.findById(idReserva)
                .orElseThrow(() -> new IllegalArgumentException("reserva.error.noExiste"));

        if (ReservaService.CANCELADA.equals(reserva.getEstado())) {
            throw new IllegalStateException("gestion.error.cancelada");
        }
        if (cantidad < 1) {
            throw new IllegalStateException("gestion.error.cantidad");
        }

        Servicio servicio = servicioRepository.findById(idServicio)
                .orElseThrow(() -> new IllegalStateException("gestion.error.servicio"));

        // El servicio tiene que ser del mismo hotel que la reserva
        if (!servicio.getEmpresa().getIdEmpresa().equals(reserva.getEmpresa().getIdEmpresa())) {
            throw new IllegalStateException("gestion.error.servicio");
        }
        if (!servicio.isActivo()) {
            throw new IllegalStateException("gestion.error.inactivo");
        }

        // Si el servicio ya estaba en la reserva, solo se suma la cantidad
        ReservaServicio rs = reservaServicioRepository
                .findByReservaIdReservaAndServicioIdServicio(idReserva, idServicio)
                .orElse(null);

        BigDecimal precio;
        if (rs == null) {
            rs = new ReservaServicio();
            rs.setEmpresa(reserva.getEmpresa());
            rs.setReserva(reserva);
            rs.setServicio(servicio);
            rs.setCantidad(cantidad);
            rs.setPrecioUnitario(servicio.getPrecio());
            precio = servicio.getPrecio();
        } else {
            rs.setCantidad(rs.getCantidad() + cantidad);
            precio = rs.getPrecioUnitario();
        }
        reservaServicioRepository.save(rs);

        // Criterio de la US-10: el servicio se suma al total de la reserva
        reserva.setTotal(reserva.getTotal().add(precio.multiply(BigDecimal.valueOf(cantidad))));
        reservaRepository.save(reserva);
    }
    
        @Transactional(readOnly = true)
    public void validarServiciosElegidos(Integer idEmpresa,
            List<Integer> idServicios, List<Integer> cantidades) {

        if (idServicios == null || idServicios.isEmpty()) {
            return;
        }
        if (cantidades == null || cantidades.size() != idServicios.size()) {
            throw new IllegalStateException("gestion.error.cantidad");
        }
        for (int i = 0; i < idServicios.size(); i++) {
            Integer cantidad = cantidades.get(i);
            if (cantidad == null || cantidad < 0 || cantidad > 20) {
                throw new IllegalStateException("gestion.error.cantidad");
            }
            if (cantidad == 0) {
                continue;
            }
            Servicio servicio = servicioRepository.findById(idServicios.get(i))
                    .orElseThrow(() -> new IllegalStateException("gestion.error.servicio"));
            if (!servicio.getEmpresa().getIdEmpresa().equals(idEmpresa)) {
                throw new IllegalStateException("gestion.error.servicio");
            }
            if (!servicio.isActivo()) {
                throw new IllegalStateException("gestion.error.inactivo");
            }
        }
    }

    @Transactional
    public BigDecimal agregarServiciosElegidos(Integer idReserva,
            List<Integer> idServicios, List<Integer> cantidades) {

        BigDecimal agregado = BigDecimal.ZERO;
        if (idServicios == null || cantidades == null) {
            return agregado;
        }
        for (int i = 0; i < idServicios.size(); i++) {
            int cantidad = cantidades.get(i);
            if (cantidad > 0) {
                Servicio servicio = servicioRepository.findById(idServicios.get(i)).orElseThrow();
                agregar(idReserva, idServicios.get(i), cantidad);
                agregado = agregado.add(servicio.getPrecio().multiply(BigDecimal.valueOf(cantidad)));
            }
        }
        return agregado;
    }

    @Transactional
    public void quitar(Integer idReservaServicio) {

        ReservaServicio rs = reservaServicioRepository.findById(idReservaServicio)
                .orElseThrow(() -> new IllegalArgumentException("gestion.error.noExiste"));
        Reserva reserva = rs.getReserva();

        if (ReservaService.CANCELADA.equals(reserva.getEstado())) {
            throw new IllegalStateException("gestion.error.cancelada");
        }

        // No se puede quitar si el nuevo total queda menor a lo ya pagado
        BigDecimal nuevoTotal = reserva.getTotal().subtract(rs.getSubtotal());
        if (nuevoTotal.compareTo(pagoService.getTotalPagado(reserva.getIdReserva())) < 0) {
            throw new IllegalStateException("gestion.error.pagos");
        }

        reserva.setTotal(nuevoTotal);
        reservaRepository.save(reserva);
        reservaServicioRepository.delete(rs);
    }
}
