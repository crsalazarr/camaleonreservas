package logica;

import interfaces.IEvento;
import java.sql.Connection;
import java.sql.SQLException;
import persistencia.EEvento;

public class Evento implements IEvento {

    // Atributos públicos como en el original
    public int pkidEvento;
    public String direccionEvento;
    public String nombreEvento;
    public String descripcionEvento;
    public int fkTipoEvento;

    // Constructor vacío
    public Evento() {}

    // Constructor con parámetros
    public Evento(String direccionEvento, String nombreEvento, String descripcionEvento, int fkTipoEvento) {
        this.direccionEvento = direccionEvento;
        this.nombreEvento = nombreEvento;
        this.descripcionEvento = descripcionEvento;
        this.fkTipoEvento = fkTipoEvento;
    }

    // Métodos implementados
    @Override
    public int registrarEvento(Connection con, String direccionEvento, String nombreEvento, 
                             String descripcionEvento, int fkTipoEvento) throws SQLException {
        EEvento eEvento = new EEvento();
        return eEvento.insertEvento(con, nombreEvento, descripcionEvento, fkTipoEvento, direccionEvento);
    }

  

    @Override
    public void actualizarEvento(String direccionEvento, String nombreEvento, 
                               String descripcionEvento, int fkTipoEvento) {
        this.direccionEvento = direccionEvento;
        this.nombreEvento = nombreEvento;
        this.descripcionEvento = descripcionEvento;
        this.fkTipoEvento = fkTipoEvento;
    }


}