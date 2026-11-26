package com.tramaco.modelo;

import jakarta.persistence.*;
import java.util.List;

@Entity
@Table(name = "conductor")
public class Conductor {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String nombre;
    private String licencia;

    @OneToMany(mappedBy = "conductor", cascade = CascadeType.ALL)
    private List<GuiaRemision> guiasRemision;

    public Conductor() {}

    // Getters y Setters
    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getNombre() { return nombre; }
    public void setNombre(String nombre) { this.nombre = nombre; }

    public String getLicencia() { return licencia; }
    public void setLicencia(String licencia) { this.licencia = licencia; }

    public List<GuiaRemision> getGuiasRemision() { return guiasRemision; }
    public void setGuiasRemision(List<GuiaRemision> guiasRemision) { this.guiasRemision = guiasRemision; }
}
