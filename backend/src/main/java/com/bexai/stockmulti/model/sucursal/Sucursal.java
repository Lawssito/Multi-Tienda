package com.bexai.stockmulti.model.sucursal;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * MODEL (entidad): representa la tabla "sucursales" en PostgreSQL.
 * Hibernate crea y actualiza la tabla a partir de esta clase (ddl-auto: update).
 */
@Entity                       // esta clase es una tabla
@Table(name = "sucursales")   // nombre de la tabla
@Data                         // Lombok: getters, setters, equals, toString
@NoArgsConstructor            // constructor vacío (lo exige JPA)
@AllArgsConstructor           // constructor con todos los campos
public class Sucursal {

    @Id                                                   // clave primaria
    @GeneratedValue(strategy = GenerationType.IDENTITY)   // autoincremental en la BD
    private Long id;

    @NotBlank(message = "El nombre es obligatorio")
    @Size(max = 80, message = "El nombre no puede superar 80 caracteres")
    @Column(nullable = false, unique = true, length = 80)
    private String nombre;

    @Size(max = 150, message = "La dirección no puede superar 150 caracteres")
    @Column(length = 150)
    private String direccion;

    // true = operativa, false = deshabilitada por gerencia
    @Column(nullable = false)
    private boolean activa = true;
}
