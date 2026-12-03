package com.hotel.service;

import com.hotel.domain.Habitacion;
import com.hotel.domain.ReservaCliente;
import com.hotel.domain.Usuario;
import com.hotel.repository.HabitacionRepository;
import com.hotel.repository.ReservaClienteRepository;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ReservaClienteService {

    private final ReservaClienteRepository reservaClienteRepository;
    private final HabitacionRepository habitacionRepository;

    public ReservaClienteService(
            ReservaClienteRepository reservaClienteRepository,
            HabitacionRepository habitacionRepository) {
        this.reservaClienteRepository = reservaClienteRepository;
        this.habitacionRepository = habitacionRepository;
    }

    @Transactional(readOnly = true)
    public List<ReservaCliente> getReservasCliente(Integer idCliente) {
        return reservaClienteRepository.findByClienteIdUsuario(idCliente);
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
        reserva.setEmpresa(habitacion.getEmpresa()); // <-- Aquí va el punto 2
        reserva.setCliente(cliente);
        reserva.setHabitacion(habitacion);
        reserva.setFechaEntrada(fechaEntrada);
        reserva.setFechaSalida(fechaSalida);
        reserva.setEstado("PENDIENTE");
        reserva.setTotal(total);

        return reservaClienteRepository.save(reserva);
    }
}
