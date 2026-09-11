package uy.topcat.pd_backend.model;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.experimental.SuperBuilder;

import java.util.HashSet;
import java.util.Set;

@Getter
@Setter
@Entity
@NoArgsConstructor
@SuperBuilder
@Table(name = "incidencia", schema = "proyecto")
@PrimaryKeyJoinColumn(name = "id_instancia_incidencia")
public class Incidencia extends Instancia{

    @Column(name = "lugar", nullable = false)
    private String lugar;

    @OneToMany(mappedBy = "incidencia")
    private Set<Involucrado> involucrados = new HashSet<>();
}
