package interfaces;

import jakarta.mail.MessagingException;
import java.sql.Connection;
import java.sql.Time;
import java.util.Date;
import java.util.List;
import logica.Notificacion;

public interface INotificacion {
   
void enviarCorreoReserva(int idUsuario, int idReserva);
void registrarNotificacion(Connection con, int idUsuario, String mensaje, String estado);
void enviarCorreo(String destinatario, String asunto, String mensajeHTML) throws MessagingException;

}