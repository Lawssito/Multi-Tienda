package com.bexai.stockmulti.model.conteo;

import com.bexai.stockmulti.model.sucursal.Sucursal;
import com.bexai.stockmulti.model.usuario.Usuario;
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

import java.time.Instant;

/** MODEL: tabla "conteos". Conteo masivo de una sucursal: lo hace el operador y lo revisa el encargado. */
@Entity
@Table(name = "conteos")
@Data
@NoArgsConstructor
public class Conteo {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(optional = false)
    @JoinColumn(name = "sucursal_id")
    private Sucursal sucursal;

    @ManyToOne
    @JoinColumn(name = "usuario_id")
    private Usuario usuario;   // operador que lo hizo

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 12)
    private EstadoConteo estado = EstadoConteo.EN_CURSO;

    @Column(name = "fecha_inicio", nullable = false)
    private Instant fechaInicio = Instant.now();

    @Column(name = "fecha_envio")
    private Instant fechaEnvio;
}
