package uy.topcat.pd_backend.model;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.io.Serializable;
import java.util.HashSet;
import java.util.Set;

@Getter
@Setter
@Entity
@Table(name = "involucrado", schema = "proyecto")
public class Involucrado {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_involucrado")
    private Long id;

    @Column(nullable = false, length = 30)
    private String nombre;



    @ManyToOne
    @JoinColumn(name = "id_incidencia")
    private Incidencia incidencia;
}
