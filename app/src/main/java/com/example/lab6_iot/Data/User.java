package com.example.lab6_iot.Data;

public class User {
    private String uid;
    private String email;
    private String fechaRegistro;

    public User() {
        // Requerido por Firebase
    }

    public User(String uid, String email, String fechaRegistro) {
        this.uid = uid;
        this.email = email;
        this.fechaRegistro = fechaRegistro;
    }

    public String getUid() { return uid; }
    public String getEmail() { return email; }
    public String getFechaRegistro() { return fechaRegistro; }

    public void setUid(String uid) { this.uid = uid; }
    public void setEmail(String email) { this.email = email; }
    public void setFechaRegistro(String fechaRegistro) { this.fechaRegistro = fechaRegistro; }
}
