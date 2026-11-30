package com.vetcare.dto;

import com.vetcare.entity.Propietario;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/** Datos del formulario de propietario con las validaciones de RN-12 (RF-04, RF-19). */
public class PropietarioForm {

    private Integer id;

    @NotBlank(message = "La identificación es obligatoria.")
    @Pattern(regexp = "^$|^[0-9]{9,12}$", message = "La identificación debe tener entre 9 y 12 dígitos, sin guiones.")
    private String identificacion;

    @NotBlank(message = "El nombre es obligatorio.")
    @Size(max = 60, message = "El nombre admite como máximo 60 caracteres.")
    private String nombre;

    @NotBlank(message = "Los apellidos son obligatorios.")
    @Size(max = 80, message = "Los apellidos admiten como máximo 80 caracteres.")
    private String apellidos;

    @NotBlank(message = "El teléfono es obligatorio.")
    @Pattern(regexp = "^$|^[0-9]{8}$", message = "El teléfono debe tener 8 dígitos, sin guiones.")
    private String telefono;

    @NotBlank(message = "El correo es obligatorio.")
    @Email(message = "Escriba un correo válido, por ejemplo nombre@dominio.com.")
    @Size(max = 120, message = "El correo admite como máximo 120 caracteres.")
    private String correo;

    @NotBlank(message = "La dirección es obligatoria.")
    @Size(max = 200, message = "La dirección admite como máximo 200 caracteres.")
    private String direccion;

    public static PropietarioForm desde(Propietario p) {
        PropietarioForm f = new PropietarioForm();
        f.id = p.getId();
        f.identificacion = p.getIdentificacion();
        f.nombre = p.getNombre();
        f.apellidos = p.getApellidos();
        f.telefono = p.getTelefono();
        f.correo = p.getCorreo();
        f.direccion = p.getDireccion();
        return f;
    }

    public Integer getId() { return id; }
    public void setId(Integer id) { this.id = id; }
    public String getIdentificacion() { return identificacion; }
    public void setIdentificacion(String identificacion) { this.identificacion = recortar(identificacion); }
    public String getNombre() { return nombre; }
    public void setNombre(String nombre) { this.nombre = recortar(nombre); }
    public String getApellidos() { return apellidos; }
    public void setApellidos(String apellidos) { this.apellidos = recortar(apellidos); }
    public String getTelefono() { return telefono; }
    public void setTelefono(String telefono) { this.telefono = recortar(telefono); }
    public String getCorreo() { return correo; }
    public void setCorreo(String correo) { this.correo = recortar(correo); }
    public String getDireccion() { return direccion; }
    public void setDireccion(String direccion) { this.direccion = recortar(direccion); }

    private static String recortar(String s) {
        return s == null ? null : s.trim();
    }
}
