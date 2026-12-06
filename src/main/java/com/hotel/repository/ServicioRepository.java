/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package com.hotel.repository;


import com.hotel.domain.Servicio;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
/**
 *
 * @author rueda
 */
@Repository
public interface ServicioRepository extends JpaRepository<Servicio, Integer> {

    //Se crea una consulta derivada para recuperar solo los productos activas
    public List<Servicio> findByActivoTrue();
    
    // US-10: servicios de un solo hotel, ordenados por nombre
    public List<Servicio> findByEmpresaIdEmpresaOrderByNombreAsc(Integer idEmpresa);

    // US-10: servicios activos de un hotel (los que se pueden agregar a una reserva)
    public List<Servicio> findByEmpresaIdEmpresaAndActivoTrueOrderByNombreAsc(Integer idEmpresa);
} 