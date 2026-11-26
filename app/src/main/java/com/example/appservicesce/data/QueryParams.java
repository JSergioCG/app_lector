package com.example.appservicesce.data;

/**
 * Parametros de una consulta al backend, compuestos por la UI.
 *
 * <p>{@link #idTam} e {@link #idCol} son {@code null} cuando no hay filtro seleccionado;
 * el cliente HTTP los traduce a {@code -1} al armar el query string, siguiendo el
 * contrato descrito en {@code specs/001-app_lector_integracion_api_odoo/contracts/http-articulo.md}.
 */
public final class QueryParams {

    private final String codeBar;
    private final int posConfigId;
    private final Integer idTam;
    private final Integer idCol;

    public QueryParams(String codeBar, int posConfigId, Integer idTam, Integer idCol) {
        this.codeBar = codeBar;
        this.posConfigId = posConfigId;
        this.idTam = idTam;
        this.idCol = idCol;
    }

    public String getCodeBar() { return codeBar; }
    public int getPosConfigId() { return posConfigId; }
    public Integer getIdTam() { return idTam; }
    public Integer getIdCol() { return idCol; }

    public QueryParams withPosConfigId(int newPosConfigId) {
        return new QueryParams(codeBar, newPosConfigId, idTam, idCol);
    }

    public QueryParams withIdTam(Integer newIdTam) {
        return new QueryParams(codeBar, posConfigId, newIdTam, idCol);
    }

    public QueryParams withIdCol(Integer newIdCol) {
        return new QueryParams(codeBar, posConfigId, idTam, newIdCol);
    }

    public QueryParams withCodeBar(String newCodeBar) {
        return new QueryParams(newCodeBar, posConfigId, idTam, idCol);
    }

    @Override
    public String toString() {
        return "QueryParams{codeBar='" + codeBar + "', posConfigId=" + posConfigId
                + ", idTam=" + idTam + ", idCol=" + idCol + "}";
    }
}
