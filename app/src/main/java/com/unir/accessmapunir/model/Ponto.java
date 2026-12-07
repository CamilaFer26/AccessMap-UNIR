package com.unir.accessmapunir.model;

public class Ponto {
    private int id;
    private String titulo;
    private String desc;
    private String cat;
    private double lat;
    private double lng;

    public Ponto(int id, String titulo, String desc, String cat, double lat, double lng){
        this.id = id;
        this.titulo = titulo;
        this.desc = desc;
        this.cat = cat;
        this.lat = lat;
        this.lng = lng;
    }

    public String getDesc() {
        return desc;
    }

    public String getTitulo() {
        return titulo;
    }

    public String getCat() {
        return cat;
    }

    public int getId() {
        return id;
    }

    public double getLat() {
        return lat;
    }

    public double getLng() {
        return lng;
    }
}
