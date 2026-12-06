package com.hotel.domain;

import jakarta.persistence.*;
import jakarta.validation.constraints.NotNull;
import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import lombok.*;

@Getter
@Setter
@NoArgsConstructor
@Entity
@Table(name = "pago")
public class PagoCliente implements Serializable {

    private static final long serialVersionUID = 1L;

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_pago")
    private Integer idPago;

    @ManyToOne
    @JoinColumn(name = "id_reserva", nullable = false)
    @NotNull(message = "La reserva no puede estar vacía.")
    private ReservaCliente reserva;

    @Column(nullable = false, precision = 12, scale = 2)
    @NotNull(message = "El monto no puede estar vacío.")
    private BigDecimal monto;

    @Column(nullable = false, columnDefinition = "ENUM('EFECTIVO','TARJETA','TRANSFERENCIA','SIMULADO')")
    private String metodo;

    @Column(nullable = false)
    private LocalDateTime fecha;

}