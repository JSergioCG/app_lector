package com.example.appservicesce.model;

/**
 * Fila del array {@code disponibles} del response del backend. Representa una combinacion
 * (sucursal + variante) donde el mismo artNombre tiene stock > 0.
 *
 * <p>{@link #posConfigId} puede ser {@code null} si el backend aun no lo expone (regresion
 * transitoria de contrato). Ver {@code specs/001-app_lector_integracion_api_odoo/data-model.md}.
 */
public final class Disponibilidad {

    private final Integer almId;
    private final String almNombre;
    private final Integer posConfigId;
    private final Integer tamId;
    private final String tamNombre;
    private final Integer colId;
    private final String colNombre;
    private final Double stock;
    private final String lotCodigoBarras;

    public Disponibilidad(Integer almId,
                          String almNombre,
                          Integer posConfigId,
                          Integer tamId,
                          String tamNombre,
                          Integer colId,
                          String colNombre,
                          Double stock,
                          String lotCodigoBarras) {
        this.almId = almId;
        this.almNombre = almNombre;
        this.posConfigId = posConfigId;
        this.tamId = tamId;
        this.tamNombre = tamNombre;
        this.colId = colId;
        this.colNombre = colNombre;
        this.stock = stock;
        this.lotCodigoBarras = lotCodigoBarras;
    }

    public Integer getAlmId() { return almId; }
    public String getAlmNombre() { return almNombre; }
    public Integer getPosConfigId() { return posConfigId; }
    public Integer getTamId() { return tamId; }
    public String getTamNombre() { return tamNombre; }
    public Integer getColId() { return colId; }
    public String getColNombre() { return colNombre; }
    public Double getStock() { return stock; }
    public String getLotCodigoBarras() { return lotCodigoBarras; }

    @Override
    public String toString() {
        return "Disponibilidad{almNombre='" + almNombre + "', posConfigId=" + posConfigId + ", stock=" + stock + "}";
    }
}
