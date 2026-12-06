/* 
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Other/SQLTemplate.sql to edit this template
 */
/**
 * Author:  rueda
 * Created: 6 dic 2026
 */

/*
 HOTEL - Esquema completo del proyecto
 IMPORTANTE: ejecutar SOLO en una base de desarrollo nueva.
 DROP DATABASE elimina cualquier dato anterior del esquema hotel.

 Las entidades Java que no existen todavía NO impiden crear estas tablas.
 No incluye credenciales de producción. Las contraseñas de prueba están como hash BCrypt.
*/

-- 1. BASE DE DATOS

DROP DATABASE IF EXISTS hotel;

CREATE DATABASE hotel
DEFAULT CHARACTER SET utf8mb4
DEFAULT COLLATE utf8mb4_unicode_ci;

USE hotel;


-- 2. TABLAS BASE

-- Tabla de empresas (hoteles)

CREATE TABLE empresa (
    id_empresa INT NOT NULL AUTO_INCREMENT,
    nombre VARCHAR(35) NOT NULL,
    correo VARCHAR(80) NOT NULL,
    telefono VARCHAR(8) NOT NULL,
    activo BOOLEAN NOT NULL DEFAULT TRUE,
    fecha_creacion TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    fecha_modificacion TIMESTAMP DEFAULT CURRENT_TIMESTAMP
        ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (id_empresa),
    UNIQUE KEY uk_empresa_nombre (nombre),
    CHECK (CHAR_LENGTH(telefono) = 8)
) ENGINE=InnoDB;


-- Tabla de roles
CREATE TABLE rol (
    id_rol INT NOT NULL AUTO_INCREMENT,
    nombre VARCHAR(20) NOT NULL,
    fecha_creacion TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    fecha_modificacion TIMESTAMP DEFAULT CURRENT_TIMESTAMP
        ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (id_rol),
    UNIQUE KEY uk_rol_nombre (nombre)
) ENGINE=InnoDB;


-- Tabla de usuarios
-- Los administradores y clientes pertenecen a un hotel.
-- El SUPERADMIN puede tener id_empresa NULL porque administra
-- toda la plataforma.

CREATE TABLE usuario (
    id_usuario INT NOT NULL AUTO_INCREMENT,
    id_empresa INT NULL,
    id_rol INT NOT NULL,
    nombre VARCHAR(50) NOT NULL,
    correo VARCHAR(80) NOT NULL,
    telefono VARCHAR(8) NOT NULL,
    contrasena VARCHAR(255) NOT NULL,
    activo BOOLEAN NOT NULL DEFAULT TRUE,
    fecha_creacion TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    fecha_modificacion TIMESTAMP DEFAULT CURRENT_TIMESTAMP
        ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (id_usuario),
    UNIQUE KEY uk_usuario_correo (correo),
    UNIQUE KEY uk_usuario_id_empresa (id_usuario, id_empresa),
    KEY idx_usuario_empresa_rol_nombre
        (id_empresa, id_rol, nombre),
    CONSTRAINT fk_usuario_empresa
        FOREIGN KEY (id_empresa)
        REFERENCES empresa(id_empresa),
    CONSTRAINT fk_usuario_rol
        FOREIGN KEY (id_rol)
        REFERENCES rol(id_rol),
    CHECK (CHAR_LENGTH(telefono) = 8)
) ENGINE=InnoDB;


-- Tabla de tipos de habitación
CREATE TABLE tipo_habitacion (
    id_tipo_habitacion INT NOT NULL AUTO_INCREMENT,
    id_empresa INT NOT NULL,
    nombre VARCHAR(50) NOT NULL,
    capacidad INT NOT NULL,
    precio_noche DECIMAL(12,2) NOT NULL,
    fecha_creacion TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    fecha_modificacion TIMESTAMP DEFAULT CURRENT_TIMESTAMP
        ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (id_tipo_habitacion),
    UNIQUE KEY uk_tipo_empresa_nombre (id_empresa, nombre),
    UNIQUE KEY uk_tipo_id_empresa (id_tipo_habitacion, id_empresa),
    CONSTRAINT fk_tipo_empresa
        FOREIGN KEY (id_empresa)
        REFERENCES empresa(id_empresa),
    CHECK (capacidad >= 1),
    CHECK (precio_noche > 0)
) ENGINE=InnoDB;


-- Tabla de habitaciones
CREATE TABLE habitacion (
    id_habitacion INT NOT NULL AUTO_INCREMENT,
    id_empresa INT NOT NULL,
    id_tipo_habitacion INT NOT NULL,
    numero VARCHAR(15) NOT NULL,
    estado ENUM(
        'DISPONIBLE',
        'OCUPADA',
        'MANTENIMIENTO'
    ) NOT NULL DEFAULT 'DISPONIBLE',
    ruta_imagen VARCHAR(1024),
    fecha_creacion TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    fecha_modificacion TIMESTAMP DEFAULT CURRENT_TIMESTAMP
        ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (id_habitacion),
    UNIQUE KEY uk_habitacion_empresa_numero (id_empresa, numero),
    UNIQUE KEY uk_habitacion_id_empresa (id_habitacion, id_empresa),
    CONSTRAINT fk_habitacion_empresa
        FOREIGN KEY (id_empresa)
        REFERENCES empresa(id_empresa),
    CONSTRAINT fk_habitacion_tipo_misma_empresa
        FOREIGN KEY (id_tipo_habitacion, id_empresa)
        REFERENCES tipo_habitacion(id_tipo_habitacion, id_empresa)
) ENGINE=InnoDB;


-- Tabla de imágenes de habitaciones


CREATE TABLE imagen_habitacion (
    id_imagen_habitacion INT NOT NULL AUTO_INCREMENT,
    id_habitacion INT NOT NULL,
    url_firebase VARCHAR(1024) NOT NULL,
    fecha_creacion TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id_imagen_habitacion),
    KEY idx_imagen_habitacion (id_habitacion),
    CONSTRAINT fk_imagen_habitacion
        FOREIGN KEY (id_habitacion)
        REFERENCES habitacion(id_habitacion)
        ON DELETE CASCADE
) ENGINE=InnoDB;


-- Tabla de servicios adicionales
CREATE TABLE servicio (
    id_servicio INT NOT NULL AUTO_INCREMENT,
    id_empresa INT NOT NULL,
    nombre VARCHAR(80) NOT NULL,
    precio DECIMAL(12,2) NOT NULL,
    activo BOOLEAN NOT NULL DEFAULT TRUE,
    fecha_creacion TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    fecha_modificacion TIMESTAMP DEFAULT CURRENT_TIMESTAMP
        ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (id_servicio),
    UNIQUE KEY uk_servicio_empresa_nombre (id_empresa, nombre),
    UNIQUE KEY uk_servicio_id_empresa (id_servicio, id_empresa),
    CONSTRAINT fk_servicio_empresa
        FOREIGN KEY (id_empresa)
        REFERENCES empresa(id_empresa),
    CHECK (precio >= 0)
) ENGINE=InnoDB;



-- 3. RESERVAS Y PAGOS
-- Estas tablas quedan preparadas para etapas posteriores.


-- Tabla de reservas
CREATE TABLE reserva (
    id_reserva INT NOT NULL AUTO_INCREMENT,
    id_empresa INT NOT NULL,
    id_cliente INT NOT NULL,
    id_habitacion INT NOT NULL,
    fecha_entrada DATE NOT NULL,
    fecha_salida DATE NOT NULL,
    estado ENUM(
        'PENDIENTE',
        'CONFIRMADA',
        'CANCELADA'
    ) NOT NULL DEFAULT 'PENDIENTE',
    total DECIMAL(12,2) NOT NULL,
    fecha_creacion TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    fecha_modificacion TIMESTAMP DEFAULT CURRENT_TIMESTAMP
        ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (id_reserva),
    UNIQUE KEY uk_reserva_id_empresa (id_reserva, id_empresa),
    KEY idx_reserva_disponibilidad
        (id_habitacion, estado, fecha_entrada, fecha_salida),
    CONSTRAINT fk_reserva_empresa
        FOREIGN KEY (id_empresa)
        REFERENCES empresa(id_empresa),
    CONSTRAINT fk_reserva_cliente_empresa
        FOREIGN KEY (id_cliente, id_empresa)
        REFERENCES usuario(id_usuario, id_empresa),
    CONSTRAINT fk_reserva_habitacion_empresa
        FOREIGN KEY (id_habitacion, id_empresa)
        REFERENCES habitacion(id_habitacion, id_empresa),
    CHECK (fecha_salida > fecha_entrada),
    CHECK (total >= 0)
) ENGINE=InnoDB;


-- Tabla de pagos
CREATE TABLE pago (
    id_pago INT NOT NULL AUTO_INCREMENT,
    id_reserva INT NOT NULL,
    monto DECIMAL(12,2) NOT NULL,
    metodo ENUM(
        'EFECTIVO',
        'TARJETA',
        'TRANSFERENCIA',
        'SIMULADO'
    ) NOT NULL,
    fecha TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    fecha_creacion TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    fecha_modificacion TIMESTAMP DEFAULT CURRENT_TIMESTAMP
        ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (id_pago),
    KEY idx_pago_reserva (id_reserva),
    CONSTRAINT fk_pago_reserva
        FOREIGN KEY (id_reserva)
        REFERENCES reserva(id_reserva),
    CHECK (monto > 0)
) ENGINE=InnoDB;


-- Tabla de servicios asociados a reservas
CREATE TABLE reserva_servicio (
    id_reserva_servicio INT NOT NULL AUTO_INCREMENT,
    id_empresa INT NOT NULL,
    id_reserva INT NOT NULL,
    id_servicio INT NOT NULL,
    cantidad INT NOT NULL DEFAULT 1,
    precio_unitario DECIMAL(12,2) NOT NULL,
    fecha_creacion TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id_reserva_servicio),
    UNIQUE KEY uk_reserva_servicio (id_reserva, id_servicio),
    CONSTRAINT fk_rs_reserva_empresa
        FOREIGN KEY (id_reserva, id_empresa)
        REFERENCES reserva(id_reserva, id_empresa),
    CONSTRAINT fk_rs_servicio_empresa
        FOREIGN KEY (id_servicio, id_empresa)
        REFERENCES servicio(id_servicio, id_empresa),
    CHECK (cantidad > 0),
    CHECK (precio_unitario >= 0)
) ENGINE=InnoDB;



-- 4. INSERCIÓN DE DATOS DE PRUEBA

-- Hoteles
INSERT INTO empresa (nombre, correo, telefono, activo)
VALUES
('Hotel Vista Verde', 'contacto@vistaverde.example', '22223333', TRUE),
('Hotel Playa Azul', 'reservas@playaazul.example', '24445555', TRUE),
('Hotel Montaña Clara', 'info@montanaclara.example', '26667777', FALSE);


-- Roles
INSERT INTO rol (nombre)
VALUES
('SUPERADMIN'),
('ADMIN'),
('CLIENTE');


-- Usuarios
-- Las contraseñas están guardadas como hash BCrypt (el que usa SecurityConfig).
-- Contraseñas de prueba (solo para desarrollo):
--   SUPERADMIN          -> HotelSuper2026!
--   ADMIN (Ana, Luis)   -> HotelAdmin2026!
--   CLIENTE (María, Carlos) -> HotelCliente2026!
INSERT INTO usuario
(id_empresa, id_rol, nombre, correo, telefono, contrasena, activo)
VALUES
(NULL, 1, 'Super Admin Demo', 'superadmin@hotel.example',
 '88880000', '$2a$10$H8S7GJ/ZqKSso3xZGhDBd.CQYOzmJG52yWdQg9u55gY0IMxIeGNme', TRUE),
(1, 2, 'Ana Administradora', 'ana.admin@hotel.example',
 '88881111', '$2a$10$XOvofq2un1vlVqaV3XBd9OQjSnDLq61LIQYoV4366boEln3vG0lk.', TRUE),
(2, 2, 'Luis Administrador', 'luis.admin@hotel.example',
 '88882222', '$2a$10$XOvofq2un1vlVqaV3XBd9OQjSnDLq61LIQYoV4366boEln3vG0lk.', TRUE),
(1, 3, 'María Cliente', 'maria.cliente@hotel.example',
 '88883333', '$2a$10$Fz/XXX67zSwUMgQTdZDvZeCV/TsiLhH/5MwbqxpsZ6AAzQnRhCzPq', TRUE),
(2, 3, 'Carlos Cliente', 'carlos.cliente@hotel.example',
 '88884444', '$2a$10$Fz/XXX67zSwUMgQTdZDvZeCV/TsiLhH/5MwbqxpsZ6AAzQnRhCzPq', TRUE);


-- Tipos de habitación
INSERT INTO tipo_habitacion
(id_empresa, nombre, capacidad, precio_noche)
VALUES
(1, 'Individual', 1, 35000.00),
(1, 'Doble', 2, 55000.00),
(1, 'Suite', 4, 90000.00),
(2, 'Estándar', 2, 45000.00),
(2, 'Familiar', 5, 80000.00),
(3, 'Individual', 1, 30000.00);


-- Habitaciones
INSERT INTO habitacion
(id_empresa, id_tipo_habitacion, numero, estado, ruta_imagen)
VALUES
(1, 1, '101', 'DISPONIBLE', 'https://cdn.prod.website-files.com/6a5736bb6fedc838991482ba/6a5b4cbc2942b45ec4089327_672f4fc0b3638bf1cc97ce59_672f496342918682cb7dd2f0_single%252520room%252520hotel.png'),
(1, 2, '102', 'DISPONIBLE', 'https://www.amsterdamforesthotel.com/images/rooms/small-double/gallery/small-double-room-amsterdam-forest-hotel-1.jpg'),
(1, 3, '201', 'MANTENIMIENTO', 'https://media.revistaad.es/photos/65c21a5605ba5d3cad2a23ba/16:9/w_3488,h_1962,c_limit/atr.royalmansion-bedroom2-mr.jpg'),
(2, 4, '101', 'DISPONIBLE', 'https://images.mirai.com/INFOROOMS/100377557/a4PK94UGEpFE2ADwtGe8/a4PK94UGEpFE2ADwtGe8_large.jpg'),
(2, 5, '202', 'OCUPADA', 'https://images.mirai.com/INFOROOMS/100377557/a4PK94UGEpFE2ADwtGe8/a4PK94UGEpFE2ADwtGe8_large.jpg'),
(3, 6, '101', 'DISPONIBLE', 'https://cdn.prod.website-files.com/6a5736bb6fedc838991482ba/6a5b4cbc2942b45ec4089327_672f4fc0b3638bf1cc97ce59_672f496342918682cb7dd2f0_single%252520room%252520hotel.png');


-- Servicios adicionales
INSERT INTO servicio
(id_empresa, nombre, precio, activo)
VALUES
(1, 'Desayuno', 5000.00, TRUE),
(1, 'Lavandería', 3500.00, TRUE),
(2, 'Transporte', 12000.00, TRUE),
(2, 'Desayuno', 6000.00, TRUE),
(3, 'Desayuno', 4500.00, TRUE);


-- Reservas de ejemplo
INSERT INTO reserva
(id_empresa, id_cliente, id_habitacion,
 fecha_entrada, fecha_salida, estado, total)
VALUES
(1, 4, 1, '2026-09-10', '2026-09-12', 'CONFIRMADA', 75000.00),
(2, 5, 4, '2026-09-16', '2026-09-18', 'CONFIRMADA', 90000.00);


-- Pagos de ejemplo
INSERT INTO pago (id_reserva, monto, metodo)
VALUES
(1, 75000.00, 'SIMULADO'),
(2, 90000.00, 'SIMULADO');


-- Servicios incluidos en reservas
INSERT INTO reserva_servicio
(id_empresa, id_reserva, id_servicio, cantidad, precio_unitario)
VALUES
(1, 1, 1, 1, 5000.00);


-- 5. VERIFICACIÓN DE LAS TABLAS
SHOW TABLES;


-- Cantidad de registros por tabla
SELECT 'empresa' AS tabla, COUNT(*) AS registros FROM empresa
UNION ALL
SELECT 'rol', COUNT(*) FROM rol
UNION ALL
SELECT 'usuario', COUNT(*) FROM usuario
UNION ALL
SELECT 'tipo_habitacion', COUNT(*) FROM tipo_habitacion
UNION ALL
SELECT 'habitacion', COUNT(*) FROM habitacion
UNION ALL
SELECT 'imagen_habitacion', COUNT(*) FROM imagen_habitacion
UNION ALL
SELECT 'servicio', COUNT(*) FROM servicio
UNION ALL
SELECT 'reserva', COUNT(*) FROM reserva
UNION ALL
SELECT 'pago', COUNT(*) FROM pago
UNION ALL
SELECT 'reserva_servicio', COUNT(*) FROM reserva_servicio;