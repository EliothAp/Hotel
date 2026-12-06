package com.hotel.repository;

import com.hotel.domain.PagoCliente;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface PagoClienteRepository extends JpaRepository<PagoCliente, Integer> {

    public List<PagoCliente> findByReservaClienteIdUsuarioOrderByIdPagoDesc(Integer idUsuario);

    public List<PagoCliente> findByReservaIdReservaOrderByIdPagoDesc(Integer idReserva);
}