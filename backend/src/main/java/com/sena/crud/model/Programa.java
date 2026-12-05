package com.sena.crud.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "programas")
public class Programa {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 120)
    private String nombre;

    @Column(nullable = false, unique = true, length = 20)
    private String codigo;

    @Column(nullable = false, length = 50)
    private String nivel;

    @Column(nullable = false)
    private Integer duracion;

    @Column(nullable = false)
    private Boolean estado = true;

    public Programa() {
    }

    public Programa(String nombre, String codigo, String nivel, Integer duracion, Boolean estado) {
        this.nombre = nombre;
        this.codigo = codigo;
        this.nivel = nivel;
        this.duracion = duracion;
        this.estado = estado;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getNombre() {
        return nombre;
    }

    public void setNombre(String nombre) {
        this.nombre = nombre;
    }

    public String getCodigo() {
        return codigo;
    }

    public void setCodigo(String codigo) {
        this.codigo = codigo;
    }

    public String getNivel() {
        return nivel;
    }

    public void setNivel(String nivel) {
        this.nivel = nivel;
    }

    public Integer getDuracion() {
        return duracion;
    }

    public void setDuracion(Integer duracion) {
        this.duracion = duracion;
    }

    public Boolean getEstado() {
        return estado;
    }

    public void setEstado(Boolean estado) {
        this.estado = estado;
    }

    /** Elimina espacios sobrantes al inicio y al final de los campos de texto. */
    public void normalizar() {
        if (nombre != null) nombre = nombre.trim();
        if (codigo != null) codigo = codigo.trim();
        if (nivel != null) nivel = nivel.trim();
        if (estado == null) estado = true;
    }

    /** Copia los valores recibidos; en PATCH solo reemplaza los campos enviados. */
    public void copiarDesde(Programa datos, boolean soloEnviados) {
        if (!soloEnviados || datos.getNombre() != null) this.nombre = datos.getNombre();
        if (!soloEnviados || datos.getCodigo() != null) this.codigo = datos.getCodigo();
        if (!soloEnviados || datos.getNivel() != null) this.nivel = datos.getNivel();
        if (!soloEnviados || datos.getDuracion() != null) this.duracion = datos.getDuracion();
        if (datos.getEstado() != null) this.estado = datos.getEstado();
    }
}
