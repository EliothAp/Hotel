package com.hotel.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.validation.constraints.NotNull;
import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

// US-09: un pago registrado para una reserva (tabla pago).
// El hotel se obtiene de la reserva, por eso no tiene id_empresa.
@Getter
@Setter
@NoArgsConstructor
@Entity
@Table(name = "pago")
public class Pago implements Serializable {

    private static final long serialVersionUID = 1L;

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_pago")
    private Integer idPago;

    @ManyToOne
    @JoinColumn(name = "id_reserva", nullable = false)
    @NotNull(message = "La reserva no puede estar vacía.")
    private Reserva reserva;

    @Column(precision = 12, scale = 2, nullable = false)
    private BigDecimal monto;

    // EFECTIVO, TARJETA, TRANSFERENCIA o SIMULADO (ENUM en la BD)
    @Column(nullable = false, length = 20)
    private String metodo;

    @Column(nullable = false)
    private LocalDateTime fecha;
}
