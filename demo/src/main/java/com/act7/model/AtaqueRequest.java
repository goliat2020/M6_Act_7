package com.act7.model;

public class AtaqueRequest {
    private String atacante;
    private int puntosAtaque;

    public AtaqueRequest() {}

    public String getAtacante() {
        return atacante;
    }

    public void setAtacante(String atacante) {
        this.atacante = atacante;
    }

    public int getPuntosAtaque() {
        return puntosAtaque;
    }

    public void setPuntosAtaque(int puntosAtaque) {
        this.puntosAtaque = puntosAtaque;
    }
}