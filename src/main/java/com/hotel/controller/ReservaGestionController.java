package com.hotel.controller;

import com.hotel.domain.Reserva;
import com.hotel.domain.Usuario;
import com.hotel.service.PagoService;
import com.hotel.service.ReservaService;
import com.hotel.service.ReservaServicioService;
import com.hotel.service.ServicioService;
import com.hotel.service.UsuarioService;
import java.math.BigDecimal;
import java.security.Principal;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import lombok.RequiredArgsConstructor;
import org.springframework.context.MessageSource;
import org.springframework.context.i18n.LocaleContextHolder;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

// US-09 y US-10: pantalla "Gestionar reserva" del admin.
// En la misma pantalla se agregan servicios extra a la reserva
// y se registran sus pagos, viendo el saldo pendiente.
@Controller
@RequiredArgsConstructor
@RequestMapping("/admin/reservas")
public class ReservaGestionController {

    private final ReservaService reservaService;
    private final ReservaServicioService reservaServicioService;
    private final PagoService pagoService;
    private final ServicioService servicioService;
    private final UsuarioService usuarioService;
    private final MessageSource messageSource;

    private Usuario obtenerAdmin(Principal principal) {
        Usuario usuario = usuarioService.getUsuarioPorCorreo(principal.getName());
        if (usuario == null || usuario.getRol() == null
                || !"ADMIN".equals(usuario.getRol().getNombre())
                || usuario.getEmpresa() == null) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN,
                    "El usuario no tiene un hotel asignado.");
        }
        return usuario;
    }

    // Busca la reserva y revisa que sea del hotel del admin
    private Reserva obtenerReservaDelHotel(Integer idReserva, Usuario usuario) {
        Reserva reserva = reservaService.getReserva(idReserva)
                .orElseThrow(() -> new ResponseStatusException(
                HttpStatus.NOT_FOUND, "La reserva no existe."));
        if (!reserva.getEmpresa().getIdEmpresa().equals(usuario.getEmpresa().getIdEmpresa())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN,
                    "La reserva no pertenece a su hotel.");
        }
        return reserva;
    }

    @GetMapping("/gestionar")
    public String gestionar(@RequestParam Integer idReserva, Principal principal, Model model) {

        Usuario usuario = obtenerAdmin(principal);
        Reserva reserva = obtenerReservaDelHotel(idReserva, usuario);

        var servicios = reservaServicioService.getServicios(idReserva);
        BigDecimal totalServicios = reservaServicioService.getTotalServicios(servicios);

        model.addAttribute("empresa", usuario.getEmpresa());
        model.addAttribute("reserva", reserva);
        model.addAttribute("noches",
                ChronoUnit.DAYS.between(reserva.getFechaEntrada(), reserva.getFechaSalida()));
        model.addAttribute("servicios", servicios);
        model.addAttribute("serviciosHotel",
                servicioService.getServiciosActivos(usuario.getEmpresa().getIdEmpresa()));
        model.addAttribute("totalServicios", totalServicios);
        model.addAttribute("estadia", reserva.getTotal().subtract(totalServicios));
        model.addAttribute("pagos", pagoService.getPagos(idReserva));
        model.addAttribute("totalPagado", pagoService.getTotalPagado(idReserva));
        model.addAttribute("saldo", pagoService.getSaldoPendiente(reserva));
        model.addAttribute("metodos", PagoService.METODOS);
        model.addAttribute("hoy", LocalDate.now());
        model.addAttribute("cancelada", ReservaService.CANCELADA.equals(reserva.getEstado()));

        return "reserva/gestionar";
    }

    @PostMapping("/servicio/agregar")
    public String agregarServicio(@RequestParam Integer idReserva,
            @RequestParam Integer idServicio,
            @RequestParam(defaultValue = "1") int cantidad,
            Principal principal, RedirectAttributes redirectAttributes) {

        obtenerReservaDelHotel(idReserva, obtenerAdmin(principal));

        String titulo = "todoOk";
        String mensaje = "gestion.servicioAgregado";
        try {
            reservaServicioService.agregar(idReserva, idServicio, cantidad);
        } catch (IllegalArgumentException | IllegalStateException e) {
            titulo = "error";
            mensaje = e.getMessage();
        }
        return volver(idReserva, titulo, mensaje, redirectAttributes);
    }

    @PostMapping("/servicio/quitar")
    public String quitarServicio(@RequestParam Integer idReserva,
            @RequestParam Integer idReservaServicio,
            Principal principal, RedirectAttributes redirectAttributes) {

        obtenerReservaDelHotel(idReserva, obtenerAdmin(principal));

        // El servicio a quitar tiene que ser de ESTA reserva
        var rs = reservaServicioService.getReservaServicio(idReservaServicio);
        if (rs.isEmpty() || !rs.get().getReserva().getIdReserva().equals(idReserva)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN,
                    "El servicio no pertenece a esta reserva.");
        }

        String titulo = "todoOk";
        String mensaje = "gestion.servicioQuitado";
        try {
            reservaServicioService.quitar(idReservaServicio);
        } catch (IllegalArgumentException | IllegalStateException e) {
            titulo = "error";
            mensaje = e.getMessage();
        }
        return volver(idReserva, titulo, mensaje, redirectAttributes);
    }

    @PostMapping("/pago/registrar")
    public String registrarPago(@RequestParam Integer idReserva,
            @RequestParam(required = false) BigDecimal monto,
            @RequestParam(required = false) String metodo,
            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fecha,
            Principal principal, RedirectAttributes redirectAttributes) {

        obtenerReservaDelHotel(idReserva, obtenerAdmin(principal));

        String titulo = "todoOk";
        String mensaje = "pago.registrado";
        try {
            pagoService.registrar(idReserva, monto, metodo, fecha);
        } catch (IllegalArgumentException | IllegalStateException e) {
            titulo = "error";
            mensaje = e.getMessage();
        }
        return volver(idReserva, titulo, mensaje, redirectAttributes);
    }

    // Manda el mensaje traducido y regresa a la misma pantalla
    private String volver(Integer idReserva, String titulo, String clave,
            RedirectAttributes redirectAttributes) {
        redirectAttributes.addFlashAttribute(titulo, messageSource.getMessage(
                clave, null, LocaleContextHolder.getLocale()));
        return "redirect:/admin/reservas/gestionar?idReserva=" + idReserva;
    }
}
