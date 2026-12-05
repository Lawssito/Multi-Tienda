package com.bexai.stockmulti.model.usuario;

import com.bexai.stockmulti.model.sucursal.Sucursal;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/**
 * MODEL: tabla "usuarios". Cada cuenta tiene un rol y, si es encargado, una sucursal fija.
 * La contraseña NUNCA se guarda en texto plano: se guarda su hash BCrypt.
 */
@Entity
@Table(name = "usuarios")
@Data
@NoArgsConstructor
public class Usuario {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 80)
    private String nombre;

    @Column(nullable = false, unique = true, length = 120)
    private String email;

    @Column(length = 20)
    private String telefono;

    @Column(name = "password_hash", nullable = false)
    private String passwordHash;

    @Enumerated(EnumType.STRING)   // se guarda como texto: "OPERADOR", "ENCARGADO"...
    @Column(nullable = false, length = 20)
    private Rol rol = Rol.OPERADOR;

    // Relación muchos-a-uno: muchos usuarios pueden pertenecer a una sucursal.
    // Crea la columna sucursal_id (clave foránea a sucursales.id). Null = sin sucursal fija.
    @ManyToOne
    @JoinColumn(name = "sucursal_id")
    private Sucursal sucursal;

    // false = cuenta recién registrada que espera la aprobación del administrador.
    // columnDefinition: las filas que ya existían en la tabla quedan aprobadas al agregar la columna.
    @Column(nullable = false, columnDefinition = "boolean default true")
    private boolean aprobado = true;

    // false = cuenta desactivada por el administrador (o pendiente): no puede iniciar sesión
    @Column(nullable = false)
    private boolean activo = false;

    // Recuperación de contraseña: código de 6 dígitos y su vencimiento
    @Column(name = "codigo_recuperacion", length = 6)
    private String codigoRecuperacion;

    @Column(name = "codigo_expira")
    private LocalDateTime codigoExpira;

    @Column(name = "fecha_creacion", nullable = false)
    private LocalDateTime fechaCreacion = LocalDateTime.now();
}
