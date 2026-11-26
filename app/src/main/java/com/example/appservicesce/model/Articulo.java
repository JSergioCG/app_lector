package com.example.appservicesce.model;

import java.util.Collections;
import java.util.List;

/**
 * Objeto de dominio del articulo devuelto por el backend en una consulta exitosa.
 *
 * <p>Cuando la respuesta tiene {@code artId == null} el objeto representa una respuesta
 * "no encontrado": solo {@code lotCodigoBarras} esta poblado y {@code disponibles} es una
 * lista vacia. Ver {@code specs/000-canon/backend-contract.md}.
 */
public final class Articulo {

    private final Integer artId;
    private final String artNombre;
    private final String modNombre;
    private final String catNombre;
    private final String subNombre;
    private final String pveNombre;
    private final String mafNombre;
    private final String matNombre;
    private final String colNombre;
    private final String tamNombre;
    private final String cofNombre;
    private final Integer almId;
    private final String almNombre;
    private final Double stock;
    private final Double caaPrecio;
    private final Double caaPrecioOferta;
    private final String basedatos;
    private final String imageSrc;
    private final String lotCodigoBarras;
    private final List<Disponibilidad> disponibles;

    public Articulo(Integer artId,
                    String artNombre,
                    String modNombre,
                    String catNombre,
                    String subNombre,
                    String pveNombre,
                    String mafNombre,
                    String matNombre,
                    String colNombre,
                    String tamNombre,
                    String cofNombre,
                    Integer almId,
                    String almNombre,
                    Double stock,
                    Double caaPrecio,
                    Double caaPrecioOferta,
                    String basedatos,
                    String imageSrc,
                    String lotCodigoBarras,
                    List<Disponibilidad> disponibles) {
        this.artId = artId;
        this.artNombre = artNombre;
        this.modNombre = modNombre;
        this.catNombre = catNombre;
        this.subNombre = subNombre;
        this.pveNombre = pveNombre;
        this.mafNombre = mafNombre;
        this.matNombre = matNombre;
        this.colNombre = colNombre;
        this.tamNombre = tamNombre;
        this.cofNombre = cofNombre;
        this.almId = almId;
        this.almNombre = almNombre;
        this.stock = stock;
        this.caaPrecio = caaPrecio;
        this.caaPrecioOferta = caaPrecioOferta;
        this.basedatos = basedatos;
        this.imageSrc = imageSrc;
        this.lotCodigoBarras = lotCodigoBarras;
        this.disponibles = disponibles == null ? Collections.<Disponibilidad>emptyList()
                : Collections.unmodifiableList(disponibles);
    }

    public Integer getArtId() { return artId; }
    public String getArtNombre() { return artNombre; }
    public String getModNombre() { return modNombre; }
    public String getCatNombre() { return catNombre; }
    public String getSubNombre() { return subNombre; }
    public String getPveNombre() { return pveNombre; }
    public String getMafNombre() { return mafNombre; }
    public String getMatNombre() { return matNombre; }
    public String getColNombre() { return colNombre; }
    public String getTamNombre() { return tamNombre; }
    public String getCofNombre() { return cofNombre; }
    public Integer getAlmId() { return almId; }
    public String getAlmNombre() { return almNombre; }
    public Double getStock() { return stock; }
    public Double getCaaPrecio() { return caaPrecio; }
    public Double getCaaPrecioOferta() { return caaPrecioOferta; }
    public String getBasedatos() { return basedatos; }
    public String getImageSrc() { return imageSrc; }
    public String getLotCodigoBarras() { return lotCodigoBarras; }
    public List<Disponibilidad> getDisponibles() { return disponibles; }

    public boolean isFound() {
        return artId != null;
    }

    @Override
    public String toString() {
        return "Articulo{artId=" + artId + ", artNombre='" + artNombre + "', disponibles=" + disponibles.size() + "}";
    }
}
