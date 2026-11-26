package com.tramaco.modelo;

import jakarta.persistence.*;
import java.util.List;

@Entity
@Table(name = "sucursal")
public class Sucursal {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String nombre;
    private String ciudad;

    // Relación Uno a Muchos: Una sucursal tiene muchas guías
    @OneToMany(mappedBy = "sucursal", cascade = CascadeType.ALL)
    private List<GuiaRemision> guiasRemision;

    public Sucursal() {}

    // Getters y Setters
    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getNombre() { return nombre; }
    public void setNombre(String nombre) { this.nombre = nombre; }

    public String getCiudad() { return ciudad; }
    public void setCiudad(String ciudad) { this.ciudad = ciudad; }

    public List<GuiaRemision> getGuiasRemision() { return guiasRemision; }
    public void setGuiasRemision(List<GuiaRemision> guiasRemision) { this.guiasRemision = guiasRemision; }
}