package com.hotel.controller;

import com.hotel.domain.PagoCliente;
import com.hotel.domain.ReservaCliente;
import com.hotel.domain.Usuario;
import com.hotel.service.ReservaClienteService;
import com.hotel.service.ReservaServicioService;
import com.hotel.service.UsuarioService;
import java.math.BigDecimal;
import java.security.Principal;
import java.time.LocalDate;
import java.util.List;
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

@Controller
@RequestMapping("/cliente/reservaCliente")
public class ReservaClienteController {

    private final ReservaClienteService reservaClienteService;
    private final UsuarioService usuarioService;
    private final ReservaServicioService reservaServicioService;
    private final MessageSource messageSource;

    public ReservaClienteController(
            ReservaClienteService reservaClienteService,
            UsuarioService usuarioService,
            ReservaServicioService reservaServicioService,
            MessageSource messageSource) {
        this.reservaClienteService = reservaClienteService;
        this.usuarioService = usuarioService;
        this.reservaServicioService = reservaServicioService;
        this.messageSource = messageSource;
    }

    @GetMapping("/listado")
    public String listado(Principal principal, Model model) {
        Usuario cliente = obtenerCliente(principal);
        var reservas = reservaClienteService.getReservasCliente(cliente.getIdUsuario());
        model.addAttribute("usuario", cliente);
        model.addAttribute("empresa", cliente.getEmpresa());
        model.addAttribute("reservas", reservas);
        model.addAttribute("totalReservas", reservas.size());
        return "/reservaCliente/listado";
    }

    @PostMapping("/crear")
    public String crearReserva(
            @RequestParam() Integer idHabitacion,
            @RequestParam() @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fechaEntrada,
            @RequestParam() @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fechaSalida,
            @RequestParam(required = false) List<Integer> idServicios,
            @RequestParam(required = false) List<Integer> cantidades,
            Principal principal,
            RedirectAttributes redirectAttributes) {

        Usuario cliente = obtenerCliente(principal);

       
        try {
            reservaServicioService.validarServiciosElegidos(
                    cliente.getEmpresa().getIdEmpresa(), idServicios, cantidades);
        } catch (IllegalStateException ex) {
            redirectAttributes.addFlashAttribute("error", messageSource.getMessage(
                    ex.getMessage(), null, LocaleContextHolder.getLocale()));
            return "redirect:/cliente/inicio";
        }

        try {
            ReservaCliente reserva = reservaClienteService.crearReservaPendiente(
                    cliente, idHabitacion, fechaEntrada, fechaSalida);

            
            BigDecimal servicios = reservaServicioService.agregarServiciosElegidos(
                    reserva.getIdReserva(), idServicios, cantidades);
            BigDecimal total = reserva.getTotal().add(servicios);

            redirectAttributes.addFlashAttribute(
                    "mensaje",
                    messageSource.getMessage("reservaCliente.creada",
                            new Object[]{reserva.getIdReserva(), total},
                            LocaleContextHolder.getLocale()));
            return "redirect:/cliente/reservaCliente/listado";
        } catch (IllegalArgumentException | IllegalStateException ex) {
            redirectAttributes.addFlashAttribute("error", ex.getMessage());
            return "redirect:/cliente/inicio";
        }
    }

    @PostMapping("/pagar")
    public String pagarReserva(
            @RequestParam() Integer idReserva,
            @RequestParam(defaultValue = "SIMULADO") String metodoPago,
            Principal principal,
            RedirectAttributes redirectAttributes) {

        Usuario cliente = obtenerCliente(principal);

        try {
            PagoCliente pago = reservaClienteService.pagarReserva(
                    idReserva, cliente.getIdUsuario(), metodoPago);
            redirectAttributes.addFlashAttribute(
                    "mensaje",
                    "Pago #" + pago.getIdPago()
                    + " registrado por ₡" + pago.getMonto()
                    + " (" + pago.getMetodo()
                    + "). La reserva #" + idReserva + " ahora está CONFIRMADA.");
        } catch (IllegalArgumentException | IllegalStateException ex) {
            redirectAttributes.addFlashAttribute("error", ex.getMessage());
        }

        return "redirect:/cliente/reservaCliente/listado";
    }

    @PostMapping("/cancelar")
    public String cancelarReserva(
            @RequestParam() Integer idReserva,
            Principal principal,
            RedirectAttributes redirectAttributes) {

        Usuario cliente = obtenerCliente(principal);

        try {
            ReservaCliente reserva = reservaClienteService.cancelarReserva(idReserva, cliente.getIdUsuario());
            redirectAttributes.addFlashAttribute(
                    "mensaje",
                    "Reserva #" + reserva.getIdReserva() + " cancelada correctamente.");
        } catch (IllegalArgumentException | IllegalStateException ex) {
            redirectAttributes.addFlashAttribute("error", ex.getMessage());
        }

        return "redirect:/cliente/reservaCliente/listado";
    }

    private Usuario obtenerCliente(Principal principal) {
        if (principal == null) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Debe iniciar sesión.");
        }

        Usuario usuario = usuarioService.getUsuarioPorCorreo(principal.getName());
        if (usuario == null) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "No se encontró el usuario.");
        }

        if (usuario.getRol() == null || !"CLIENTE".equals(usuario.getRol().getNombre())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Esta acción es solamente para clientes.");
        }

        if (usuario.getEmpresa() == null || !usuario.getEmpresa().isActivo()) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "El hotel asociado al usuario no está disponible.");
        }

        return usuario;
    }
}
