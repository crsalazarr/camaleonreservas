package logica;

import interfaces.INotificacion;
import jakarta.mail.MessagingException;
import java.sql.Connection;
import java.sql.Time;
import java.util.Date;
import persistencia.ENotificacion;

public class Notificacion implements INotificacion {

    // Atributos públicos, sin getter ni setter
    public int pkidnotificacion;
    public Time horanotificacion;
    public Date fechanotificacion;
    public String mensajenotificacion;
    public String estadonotificacion;
    public int fkidreserva;
    public int fkidcanalnotificacion;

    // Constructor vacío
    public Notificacion() {}

    @Override
    public void enviarCorreoReserva(int idUsuario, int idReserva) {
        ENotificacion en = new ENotificacion();
        en.selectCorreoReserva(idUsuario, idReserva);
    }

    @Override
    public void registrarNotificacion(Connection con, int idUsuario, String mensaje, String estado) {
        ENotificacion en = new ENotificacion();
        en.insertNotificacion(con, idUsuario, mensaje, estado);
    }

    @Override
    public void enviarCorreo(String destinatario, String asunto, String mensajeHTML) throws MessagingException {
        ENotificacion en = new ENotificacion();
        en.selectCorreoReserva(fkidreserva, fkidreserva);
    }
}