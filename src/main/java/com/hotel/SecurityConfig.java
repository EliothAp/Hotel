package com.hotel;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.authentication.DisabledException;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

@Configuration
public class SecurityConfig {

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http)
            throws Exception {

        http
                .authorizeHttpRequests(auth -> auth
                // Acceso público
                .requestMatchers(
                        "/",
                        "/login",
                        "/usuario/registro",
                        "/usuario/registrar",
                        "/consultas/**",
                        "/css/**",
                        "/js/**",
                        "/images/**",
                        "/img/**",
                        "/webjars/**"
                ).permitAll()
                // Redirección por rol después del login
                .requestMatchers("/inicio-rol").authenticated()
                // SUPERADMIN
                .requestMatchers(
                        "/superadmin/**",
                        "/empresa/**",
                        "/usuario/listado",
                        "/usuario/nuevo",
                        "/usuario/guardar",
                        "/usuario/modificar",
                        "/usuario/actualizar",
                        "/usuario/eliminar",
                        "/usuario/administradores"
                ).hasRole("SUPERADMIN")
                // ADMIN
                .requestMatchers(
                        "/admin/**",
                        "/habitacion/**",
                        "/tipoHabitacion/**",
                        "/servicio/**",
                        "/usuario/clientes"
                ).hasRole("ADMIN")
                // CLIENTE
                .requestMatchers(
                        "/cliente/**"
                ).hasRole("CLIENTE")
                // Cualquier otra ruta requiere sesión
                .anyRequest().authenticated()
                )
                .formLogin(form -> form
                .loginPage("/login")
                .loginProcessingUrl("/login")
                .defaultSuccessUrl("/inicio-rol", true)
                // US-14: si la cuenta o el hotel están desactivados se
                // muestra un mensaje distinto al de datos incorrectos
                .failureHandler((request, response, exception) -> {
                    if (exception instanceof DisabledException) {
                        response.sendRedirect(
                                request.getContextPath() + "/login?inactivo");
                    } else {
                        response.sendRedirect(
                                request.getContextPath() + "/login?error");
                    }
                })
                .permitAll()
                )
                // US-14: al cerrar sesión se borra la sesión y su cookie
                .logout(logout -> logout
                .logoutUrl("/logout")
                .invalidateHttpSession(true)
                .clearAuthentication(true)
                .deleteCookies("JSESSIONID")
                .logoutSuccessUrl("/login?logout")
                .permitAll()
                );

        return http.build();
    }

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }
}
