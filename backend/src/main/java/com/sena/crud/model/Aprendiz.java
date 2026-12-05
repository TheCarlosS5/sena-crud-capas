package com.sena.crud.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.LocalDate;

@Entity
@Table(name = "aprendices")
public class Aprendiz {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 20)
    private String documento;

    @Column(nullable = false, length = 80)
    private String nombres;

    @Column(nullable = false, length = 80)
    private String apellidos;

    @Column(nullable = false, unique = true, length = 150)
    private String correo;

    @Column(nullable = false, length = 20)
    private String telefono;

    @Column(name = "fecha_nacimiento", nullable = false)
    private LocalDate fechaNacimiento;

    @Column(nullable = false, length = 80)
    private String ciudad;

    @Column(nullable = false, length = 20)
    private String estado = "Activo";

    public Aprendiz() {
    }

    public Aprendiz(
            String documento,
            String nombres,
            String apellidos,
            String correo,
            String telefono,
            LocalDate fechaNacimiento,
            String ciudad,
            String estado) {
        this.documento = documento;
        this.nombres = nombres;
        this.apellidos = apellidos;
        this.correo = correo;
        this.telefono = telefono;
        this.fechaNacimiento = fechaNacimiento;
        this.ciudad = ciudad;
        this.estado = estado;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getDocumento() {
        return documento;
    }

    public void setDocumento(String documento) {
        this.documento = documento;
    }

    public String getNombres() {
        return nombres;
    }

    public void setNombres(String nombres) {
        this.nombres = nombres;
    }

    public String getApellidos() {
        return apellidos;
    }

    public void setApellidos(String apellidos) {
        this.apellidos = apellidos;
    }

    public String getCorreo() {
        return correo;
    }

    public void setCorreo(String correo) {
        this.correo = correo;
    }

    public String getTelefono() {
        return telefono;
    }

    public void setTelefono(String telefono) {
        this.telefono = telefono;
    }

    public LocalDate getFechaNacimiento() {
        return fechaNacimiento;
    }

    public void setFechaNacimiento(LocalDate fechaNacimiento) {
        this.fechaNacimiento = fechaNacimiento;
    }

    public String getCiudad() {
        return ciudad;
    }

    public void setCiudad(String ciudad) {
        this.ciudad = ciudad;
    }

    public String getEstado() {
        return estado;
    }

    public void setEstado(String estado) {
        this.estado = estado;
    }

    /** Elimina espacios sobrantes al inicio y al final de los campos de texto. */
    public void normalizar() {
        if (documento != null) documento = documento.trim();
        if (nombres != null) nombres = nombres.trim();
        if (apellidos != null) apellidos = apellidos.trim();
        if (correo != null) correo = correo.trim();
        if (telefono != null) telefono = telefono.trim();
        if (ciudad != null) ciudad = ciudad.trim();
        if (estado == null || estado.isBlank()) estado = "Activo";
    }

    /** Copia los valores recibidos; en PATCH solo reemplaza los campos enviados. */
    public void copiarDesde(Aprendiz datos, boolean soloEnviados) {
        if (!soloEnviados || datos.getDocumento() != null) this.documento = datos.getDocumento();
        if (!soloEnviados || datos.getNombres() != null) this.nombres = datos.getNombres();
        if (!soloEnviados || datos.getApellidos() != null) this.apellidos = datos.getApellidos();
        if (!soloEnviados || datos.getCorreo() != null) this.correo = datos.getCorreo();
        if (!soloEnviados || datos.getTelefono() != null) this.telefono = datos.getTelefono();
        if (!soloEnviados || datos.getFechaNacimiento() != null) this.fechaNacimiento = datos.getFechaNacimiento();
        if (!soloEnviados || datos.getCiudad() != null) this.ciudad = datos.getCiudad();
        if (datos.getEstado() != null && !datos.getEstado().isBlank()) this.estado = datos.getEstado();
    }
}
