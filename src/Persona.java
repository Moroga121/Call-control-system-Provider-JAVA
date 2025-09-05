public class Persona {
    
    private String numTel;
    private String numTelDest;
    private String tipoTransaccion;
    private String tipoTelefono;
    private String prefijo;
    private String tipo_llamada;
    private String duracion;
    
    // Constructor vacío
    public Persona() {
    }

    // Constructor con parámetros
    public Persona(String numTel, String numTelDest ,String tipoTransaccion, String tipoTelefono ,String prefijo, String hora_inicio,  String hora_fin, String tipo_llamada,String duracion) {
        this.numTel = numTel;
        this.numTelDest = numTelDest;
        this.tipoTransaccion = tipoTransaccion;
        this.tipoTelefono = tipoTelefono;
        this.prefijo = prefijo;
        this.tipo_llamada = tipo_llamada;
        this.duracion = duracion;


    }

    // Getters y Setters
    public String getNumTel() {
        return numTel;
    }

    public void setNumTel(String numTel) {
        this.numTel = numTel;
    }

   public String getNumTelDest() {
    return numTelDest;
}

public void setNumTelDest(String numTelDest) {
    this.numTelDest = numTelDest;
}
    public String getTipoTransaccion() {
        return tipoTransaccion;
    }

    public void setTipoTransaccion(String tipoTransaccion) {
        this.tipoTransaccion = tipoTransaccion;
    }

    public String getTipoTelefono() {
        return tipoTelefono;
    }

    public void setTipoTelefono(String tipoTelefono) {
        this.tipoTelefono = tipoTelefono;
    }
     public String getPrefijo() {
        return prefijo;
    }

    public void setPrefijo(String prefijo) {
        this.prefijo = prefijo;
    }

    public String getTipo_llamada() {
        return tipo_llamada;
    }

    public void setTipo_llamada(String tipo_llamada) {
        this.tipo_llamada = tipo_llamada;
    }

        public String getduracion() {
        return duracion;
    }

    public void setduracion(String duracion) {
        this.duracion = duracion;
    }
}