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
@Table(name = "itr", schema = "proyecto")
public class Itr {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_itr")
    private Long id;

    @Column(nullable = false, length = 30)
    private String nombre;

    @OneToMany(mappedBy = "itr")
    private Set<Carrera> carreras = new HashSet<>();
}
