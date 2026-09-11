package uy.topcat.pd_backend.model;

import java.time.LocalDate;
import jakarta.persistence.*;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@Entity
@NoArgsConstructor
@Table(name = "estudiantes", schema = "proyecto")
@PrimaryKeyJoinColumn(name = "id_estudiante")
public class Estudiante extends Usuario {

  @Column(name = "fecha_nacimiento", nullable = false)
  private LocalDate fechaNacimiento;

  @Column(length = 50)
  private String sede;

  @Column(length = 50)
  private String departamento;

  @Column(length = 100)
  private String direccion;

  @Column(name = "sistema_salud", length = 50)
  private String sistemaSalud;

  @Column(name = "motivo_derivacion", length = 200)
  private String motivoDerivacion;

  @Column(length = 200)
  private String observaciones;

  @Column(name = "observaciones_conf", length = 200)
  private String observacionesConfidenciales;

  @ManyToOne(fetch = FetchType.LAZY)
  @JoinColumn(name = "id_carrera")
  private Carrera carrera;

  @ManyToOne(fetch = FetchType.LAZY)
  @JoinColumn(name = "id_grupo")
  private Grupo grupo;
}
