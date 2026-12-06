package com.hotel.repository;

import com.hotel.domain.Pago;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface PagoRepository extends JpaRepository<Pago, Integer> {

    // US-09: pagos de una reserva, el más reciente primero
    public List<Pago> findByReservaIdReservaOrderByFechaDesc(Integer idReserva);
}
