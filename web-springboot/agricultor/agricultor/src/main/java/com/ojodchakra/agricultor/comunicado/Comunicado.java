package com.ojodchakra.agricultor.comunicado;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.LocalDateTime;

/** Mapea la tabla que crea Django (monitoreo_comunicado). La app solo la lee. */
@Entity
@Table(name = "monitoreo_comunicado")
public class Comunicado {

    @Id
    @Column(length = 100)
    private String id;

    @Column(nullable = false, length = 120)
    private String titulo;

    @Column(nullable = false, columnDefinition = "TEXT")
    private String mensaje;

    @Column(nullable = false, length = 10)
    private String alcance;

    private Double latitud;

    private Double longitud;

    @Column(name = "radio_km")
    private Double radioKm;

    @Column(nullable = false)
    private LocalDateTime creado;

    @Column(nullable = false)
    private boolean activo;

    protected Comunicado() {
        // Lo exige JPA
    }

    public Comunicado(String id, String titulo, String mensaje, String alcance, Double latitud,
                      Double longitud, Double radioKm, LocalDateTime creado, boolean activo) {
        this.id = id;
        this.titulo = titulo;
        this.mensaje = mensaje;
        this.alcance = alcance;
        this.latitud = latitud;
        this.longitud = longitud;
        this.radioKm = radioKm;
        this.creado = creado;
        this.activo = activo;
    }

    public String getId() { return id; }
    public String getTitulo() { return titulo; }
    public String getMensaje() { return mensaje; }
    public String getAlcance() { return alcance; }
    public Double getLatitud() { return latitud; }
    public Double getLongitud() { return longitud; }
    public Double getRadioKm() { return radioKm; }
    public LocalDateTime getCreado() { return creado; }
    public boolean isActivo() { return activo; }
}
