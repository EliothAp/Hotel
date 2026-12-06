package com.hotel.repository;

import com.hotel.domain.ReservaCliente;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

@Repository
public interface ReservaClienteRepository extends JpaRepository<ReservaCliente, Integer> {

    public List<ReservaCliente> findByClienteIdUsuarioOrderByIdReservaDesc(Integer idUsuario);

    public Optional<ReservaCliente> findByIdReservaAndClienteIdUsuario(Integer idReserva, Integer idUsuario);

    @Query("""
        SELECT COUNT(r) > 0
        FROM ReservaCliente r
        WHERE r.habitacion.idHabitacion = :idHabitacion
          AND r.estado <> 'CANCELADA'
          AND r.fechaEntrada < :fechaSalida
          AND r.fechaSalida > :fechaEntrada
        """)
    public boolean existeTraslape(
            @Param("idHabitacion") Integer idHabitacion,
            @Param("fechaEntrada") LocalDate fechaEntrada,
            @Param("fechaSalida") LocalDate fechaSalida);
}
