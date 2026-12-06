package com.hotel.service;

import com.hotel.domain.Pago;
import com.hotel.domain.Reserva;
import com.hotel.repository.PagoRepository;
import com.hotel.repository.ReservaRepository;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

// US-09: registrar pagos de una reserva y calcular cuánto falta por cobrar.
// Cuando una regla no se cumple, se lanza una excepción cuyo mensaje es
// la clave del texto en messages.properties, para mostrarlo en pantalla.
@Service
@RequiredArgsConstructor
public class PagoService {

    // Métodos que puede registrar el admin (SIMULADO es para el pago en línea)
    public static final List<String> METODOS = List.of("EFECTIVO", "TARJETA", "TRANSFERENCIA");

    private final PagoRepository pagoRepository;
    private final ReservaRepository reservaRepository;

    @Transactional(readOnly = true)
    public List<Pago> getPagos(Integer idReserva) {
        return pagoRepository.findByReservaIdReservaOrderByFechaDesc(idReserva);
    }

    // Suma de todos los pagos de la reserva
    @Transactional(readOnly = true)
    public BigDecimal getTotalPagado(Integer idReserva) {
        return getPagos(idReserva).stream()
                .map(Pago::getMonto)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    // Saldo pendiente = total de la reserva - lo pagado
    @Transactional(readOnly = true)
    public BigDecimal getSaldoPendiente(Reserva reserva) {
        BigDecimal saldo = reserva.getTotal().subtract(getTotalPagado(reserva.getIdReserva()));
        return saldo.max(BigDecimal.ZERO);
    }

    @Transactional
    public void registrar(Integer idReserva, BigDecimal monto, String metodo, LocalDate fecha) {

        Reserva reserva = reservaRepository.findById(idReserva)
                .orElseThrow(() -> new IllegalArgumentException("reserva.error.noExiste"));

        if (ReservaService.CANCELADA.equals(reserva.getEstado())) {
            throw new IllegalStateException("pago.error.cancelada");
        }
        if (monto == null || monto.compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalStateException("pago.error.monto");
        }
        if (metodo == null || !METODOS.contains(metodo)) {
            throw new IllegalStateException("pago.error.metodo");
        }
        LocalDate hoy = LocalDate.now();
        if (fecha == null || fecha.isAfter(hoy)) {
            throw new IllegalStateException("pago.error.fecha");
        }
        // No se puede pagar más de lo que falta
        if (monto.compareTo(getSaldoPendiente(reserva)) > 0) {
            throw new IllegalStateException("pago.error.excede");
        }

        Pago pago = new Pago();
        pago.setReserva(reserva);
        pago.setMonto(monto);
        pago.setMetodo(metodo);
        // Si el pago es de hoy se guarda la hora actual; si no, el inicio del día
        pago.setFecha(fecha.equals(hoy) ? LocalDateTime.now() : fecha.atStartOfDay());
        pagoRepository.save(pago);
    }
}
