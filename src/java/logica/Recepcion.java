package logica;

import interfaces.IRecepcion;
import persistencia.ERecepcion;
import javax.sql.DataSource;

public class Recepcion implements IRecepcion {
    private DataSource dataSource;

    public Recepcion(DataSource dataSource) {
        this.dataSource = dataSource;
    }

    @Override
    public String actualizarRecepcionMobiliario(
            int idMobiliario, 
            int idReserva,
            int cantidadRecibida, 
            String condicion, 
            String observacion, 
            int cantidadDaniada) {
        
        ERecepcion rcp = new ERecepcion(this.dataSource);
        return rcp.updateRecepcionMobiliario(
                idMobiliario, 
                idReserva,
                cantidadRecibida, 
                condicion, 
                observacion, 
                cantidadDaniada);
    }
}