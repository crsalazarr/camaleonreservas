package interfaces;

public interface IRecepcion {
    String actualizarRecepcionMobiliario(
        int idMobiliario,
        int idReserva,
        int cantidadRecibida,
        String condicion,
        String observacion,
        int cantidadDaniada);
}