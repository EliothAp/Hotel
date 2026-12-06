package com.hotel.controller;

import com.hotel.domain.Servicio;
import com.hotel.domain.Usuario;
import com.hotel.service.ServicioService;
import com.hotel.service.UsuarioService;
import jakarta.validation.Valid;
import java.security.Principal;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.MessageSource;
import org.springframework.context.i18n.LocaleContextHolder;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

// US-10: CRUD de servicios extra del hotel (desayuno, lavandería...).
// Cada admin solo ve y modifica los servicios de SU hotel.
@Slf4j
@Controller
@RequiredArgsConstructor
@RequestMapping("/servicio")
public class ServicioController {

    private final ServicioService servicioService;
    private final UsuarioService usuarioService;
    private final MessageSource messageSource;

    // El hotel siempre sale del admin que inició sesión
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

    // Revisa que un servicio que ya existe sea del hotel del admin
    private void validarServicioDelHotel(Integer idServicio, Usuario usuario) {
        var servicio = servicioService.getServicio(idServicio);
        if (servicio.isPresent() && !servicio.get().getEmpresa().getIdEmpresa()
                .equals(usuario.getEmpresa().getIdEmpresa())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN,
                    "El servicio no pertenece a su hotel.");
        }
    }

    @GetMapping("/listado")
    public String listado(Principal principal, Model model) {
        Usuario usuario = obtenerAdmin(principal);
        var servicios = servicioService.getServiciosPorEmpresa(
                usuario.getEmpresa().getIdEmpresa());
        model.addAttribute("empresa", usuario.getEmpresa());
        model.addAttribute("servicios", servicios);
        model.addAttribute("totalServicios", servicios.size());
        return "servicio/listado";
    }

    @PostMapping("/guardar")
    public String guardar(@Valid Servicio servicio, BindingResult bindingResult,
            Principal principal, RedirectAttributes redirectAttributes) {

        Usuario usuario = obtenerAdmin(principal);

        if (servicio.getIdServicio() != null) {
            validarServicioDelHotel(servicio.getIdServicio(), usuario);
        }

        // El hotel no viene del formulario: se asigna el del admin
        servicio.setEmpresa(usuario.getEmpresa());

        String titulo = "todoOk";
        String mensaje = "mensaje.actualizado";

        // Se ignora el error de "empresa vacía" porque se asignó arriba
        boolean hayErrores = bindingResult.getFieldErrors().stream()
                .anyMatch(e -> !"empresa".equals(e.getField()));

        if (hayErrores) {
            titulo = "error";
            mensaje = "servicio.error04";
        } else {
            try {
                servicioService.save(servicio);
            } catch (DataIntegrityViolationException e) {
                titulo = "error";
                mensaje = "servicio.error05";
                log.error("Error al guardar el servicio: ", e);
            }
        }

        redirectAttributes.addFlashAttribute(titulo, messageSource.getMessage(
                mensaje, null, LocaleContextHolder.getLocale()));
        return "redirect:/servicio/listado";
    }

    @PostMapping("/eliminar")
    public String eliminar(@RequestParam Integer idServicio, Principal principal,
            RedirectAttributes redirectAttributes) {

        Usuario usuario = obtenerAdmin(principal);
        validarServicioDelHotel(idServicio, usuario);

        String titulo = "todoOk";
        String detalle = "mensaje.eliminado";
        try {
            servicioService.delete(idServicio);
        } catch (IllegalArgumentException e) {
            titulo = "error";
            detalle = "servicio.error01";
        } catch (IllegalStateException e) {
            // Está usado en alguna reserva: no se puede borrar
            titulo = "error";
            detalle = "servicio.error02";
        } catch (Exception e) {
            titulo = "error";
            detalle = "servicio.error03";
        }

        redirectAttributes.addFlashAttribute(titulo, messageSource.getMessage(
                detalle, null, LocaleContextHolder.getLocale()));
        return "redirect:/servicio/listado";
    }
}
