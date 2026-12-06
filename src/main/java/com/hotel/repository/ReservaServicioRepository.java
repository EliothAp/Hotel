package com.hotel.repository;

import com.hotel.domain.ReservaServicio;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface ReservaServicioRepository extends JpaRepository<ReservaServicio, Integer> {

    // US-10: servicios agregados a una reserva
    public List<ReservaServicio> findByReservaIdReserva(Integer idReserva);

    // US-10: busca si ese servicio ya está en la reserva
    public Optional<ReservaServicio> findByReservaIdReservaAndServicioIdServicio(
            Integer idReserva, Integer idServicio);
}
