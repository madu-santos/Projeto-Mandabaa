package com.mandabaa.pontos.servico;

/** Distância em linha reta entre duas coordenadas (fórmula de Haversine). */
final class CalculadoraDistancia {

    private static final double RAIO_DA_TERRA_KM = 6371.0;

    private CalculadoraDistancia() {
    }

    static double emQuilometros(double latitudeA, double longitudeA, double latitudeB, double longitudeB) {
        double deltaLatitude = Math.toRadians(latitudeB - latitudeA);
        double deltaLongitude = Math.toRadians(longitudeB - longitudeA);
        double a = Math.pow(Math.sin(deltaLatitude / 2), 2)
                + Math.cos(Math.toRadians(latitudeA)) * Math.cos(Math.toRadians(latitudeB))
                * Math.pow(Math.sin(deltaLongitude / 2), 2);
        return RAIO_DA_TERRA_KM * 2 * Math.atan2(Math.sqrt(a), Math.sqrt(1 - a));
    }
}
