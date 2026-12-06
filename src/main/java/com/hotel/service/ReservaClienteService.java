package com.hotel.service;

import com.hotel.domain.Habitacion;
import com.hotel.domain.PagoCliente;
import com.hotel.domain.ReservaCliente;
import com.hotel.domain.Usuario;
import com.hotel.repository.HabitacionRepository;
import com.hotel.repository.PagoClienteRepository;
import com.hotel.repository.ReservaClienteRepository;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ReservaClienteService {

    private final ReservaClienteRepository reservaClienteRepository;
    private final HabitacionRepository habitacionRepository;
    private final PagoClienteRepository pagoClienteRepository;

    public ReservaClienteService(
            ReservaClienteRepository reservaClienteRepository,
            HabitacionRepository habitacionRepository,
            PagoClienteRepository pagoClienteRepository) {
        this.reservaClienteRepository = reservaClienteRepository;
        this.habitacionRepository = habitacionRepository;
        this.pagoClienteRepository = pagoClienteRepository;
    }

    @Transactional(readOnly = true)
    public List<ReservaCliente> getReservasCliente(Integer idCliente) {
        return reservaClienteRepository.findByClienteIdUsuarioOrderByIdReservaDesc(idCliente);
    }

    @Transactional
    public ReservaCliente crearReservaPendiente(
            Usuario cliente,
            Integer idHabitacion,
            LocalDate fechaEntrada,
            LocalDate fechaSalida) {

        if (fechaEntrada == null || fechaSalida == null || !fechaSalida.isAfter(fechaEntrada)) {
            throw new IllegalArgumentException("La fecha de salida debe ser posterior a la fecha de entrada.");
        }

        if (fechaEntrada.isBefore(LocalDate.now())) {
            throw new IllegalArgumentException("La fecha de entrada no puede ser anterior a hoy.");
        }

        Habitacion habitacion = habitacionRepository.findById(idHabitacion)
                .orElseThrow(() -> new IllegalArgumentException("La habitación no existe."));

        if (cliente.getEmpresa() == null
                || habitacion.getEmpresa() == null
                || !cliente.getEmpresa().getIdEmpresa().equals(habitacion.getEmpresa().getIdEmpresa())) {
            throw new IllegalArgumentException("La habitación no pertenece al hotel del cliente.");
        }

        if (!"DISPONIBLE".equalsIgnoreCase(habitacion.getEstado())) {
            throw new IllegalStateException("La habitación no está disponible para reservar.");
        }

        if (reservaClienteRepository.existeTraslape(idHabitacion, fechaEntrada, fechaSalida)) {
            throw new IllegalStateException("La habitación ya se encuentra ocupada o reservada en esas fechas.");
        }

        if (habitacion.getTipoHabitacion() == null || habitacion.getTipoHabitacion().getPrecioNoche() == null) {
            throw new IllegalStateException("No se pudo obtener el precio por noche de la habitación.");
        }

        long noches = ChronoUnit.DAYS.between(fechaEntrada, fechaSalida);
        BigDecimal total = habitacion.getTipoHabitacion().getPrecioNoche()
                .multiply(BigDecimal.valueOf(noches));

        ReservaCliente reserva = new ReservaCliente();
        reserva.setEmpresa(habitacion.getEmpresa());
        reserva.setCliente(cliente);
        reserva.setHabitacion(habitacion);
        reserva.setFechaEntrada(fechaEntrada);
        reserva.setFechaSalida(fechaSalida);
        reserva.setEstado("PENDIENTE");
        reserva.setTotal(total);

        return reservaClienteRepository.save(reserva);
    }

    @Transactional
    public PagoCliente pagarReserva(Integer idReserva, Integer idCliente, String metodoPago) {
        ReservaCliente reserva = reservaClienteRepository
                .findByIdReservaAndClienteIdUsuario(idReserva, idCliente)
                .orElseThrow(() -> new IllegalArgumentException("La reserva no existe o no pertenece al cliente."));

        if (!"PENDIENTE".equalsIgnoreCase(reserva.getEstado())) {
            throw new IllegalStateException("Solo se pueden pagar reservas en estado PENDIENTE.");
        }

        if (reserva.getTotal() == null || reserva.getTotal().compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalStateException("El monto de la reserva no es válido para procesar el pago.");
        }

        String metodoLimpio = (metodoPago == null || metodoPago.isBlank())
                ? "SIMULADO"
                : metodoPago.trim().toUpperCase();

        PagoCliente pago = new PagoCliente();
        pago.setReserva(reserva);
        pago.setMonto(reserva.getTotal());
        pago.setMetodo(metodoLimpio);
        pago.setFecha(LocalDateTime.now());

        PagoCliente pagoGuardado = pagoClienteRepository.save(pago);

        reserva.setEstado("CONFIRMADA");
        reservaClienteRepository.save(reserva);

        return pagoGuardado;
    }

    @Transactional
    public ReservaCliente cancelarReserva(Integer idReserva, Integer idCliente) {
        ReservaCliente reserva = reservaClienteRepository
                .findByIdReservaAndClienteIdUsuario(idReserva, idCliente)
                .orElseThrow(() -> new IllegalArgumentException("La reserva no existe o no pertenece al cliente."));

        String estadoActual = reserva.getEstado();
        boolean esCancelable = "PENDIENTE".equalsIgnoreCase(estadoActual)
                || "CONFIRMADA".equalsIgnoreCase(estadoActual);

        if (!esCancelable) {
            throw new IllegalStateException("Solo se pueden cancelar reservas en estado PENDIENTE o CONFIRMADA.");
        }

        reserva.setEstado("CANCELADA");

        Habitacion habitacion = reserva.getHabitacion();
        if (habitacion != null) {
            habitacion.setEstado("DISPONIBLE");
            habitacionRepository.save(habitacion);
        }

        return reservaClienteRepository.save(reserva);
    }
}
