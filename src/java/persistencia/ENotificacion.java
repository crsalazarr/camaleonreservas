package persistencia;

import jakarta.mail.*;
import jakarta.mail.internet.*;
import javax.naming.Context;
import javax.naming.InitialContext;
import javax.sql.DataSource;
import java.sql.*;
import java.util.Properties;
import java.time.LocalDate;
import java.time.LocalTime;

public class ENotificacion {

    private DataSource dataSource;

    public ENotificacion() {
        try {
            Context ctx = new InitialContext();
            dataSource = (DataSource) ctx.lookup("java:comp/env/jdbc/miConexion");
        } catch (Exception e) {
            System.err.println("Error al obtener el DataSource: " + e.getMessage());
        }
    }

    public void selectCorreoReserva(int idUsuario, int idReserva) {
        try (Connection con = dataSource.getConnection()) {

            // Datos del usuario
            String correoDestino = null;
            String nombreUsuario = null;

            try (PreparedStatement ps = con.prepareStatement(
                    "SELECT nombreusuario, correousuario FROM usuario WHERE cedulausuario = ?")) {
                ps.setInt(1, idUsuario);
                try (ResultSet rs = ps.executeQuery()) {
                    if (rs.next()) {
                        nombreUsuario = rs.getString("nombreusuario");
                        correoDestino = rs.getString("correousuario");
                    }
                }
            }

            // Datos de la reserva
            String estado = "";
            String fecha = "";
            String hora = "";
            double total = 0, pagado = 0;

            try (PreparedStatement ps = con.prepareStatement("""
                SELECT r.fechainicoreserva, r.horainioreserva,
                       e.nombreestadoreserva,
                       IFNULL(SUM(d.cantidad * m.preciomobiliario), 0) AS total
                FROM reserva r
                JOIN estadoreserva e ON r.fkidestadoreserva = e.pkidestadoreserva
                JOIN detallereserva d ON r.pkidreserva = d.fkidreserva
                JOIN mobiliario m ON d.fkidmobiliario = m.pkidmobiliario
                WHERE r.pkidreserva = ?
                GROUP BY r.pkidreserva
            """)) {
                ps.setInt(1, idReserva);
                try (ResultSet rs = ps.executeQuery()) {
                    if (rs.next()) {
                        fecha = rs.getDate("fechainicoreserva").toString();
                        hora = rs.getTime("horainioreserva").toString();
                        estado = rs.getString("nombreestadoreserva");
                        total = rs.getDouble("total");
                    }
                }
            }

            // Monto pagado
            try (PreparedStatement ps = con.prepareStatement(
                    "SELECT IFNULL(SUM(montopago), 0) FROM pago WHERE fkidreserva = ?")) {
                ps.setInt(1, idReserva);
                try (ResultSet rs = ps.executeQuery()) {
                    if (rs.next()) {
                        pagado = rs.getDouble(1);
                    }
                }
            }

            double deuda = total - pagado;

            if (correoDestino != null && nombreUsuario != null) {
                String mensaje = """
    <html>
    <body style="font-family: Arial, sans-serif; background-color: #f9f9f9; padding: 20px;">
      <div style="max-width: 600px; margin: auto; background: white; border-radius: 8px; box-shadow: 0 0 10px rgba(0,0,0,0.1); padding: 20px;">
        <h2 style="color: #15b5b0;">Confirmación de Reserva</h2>
        <p>Estimado/a <strong>%s</strong>,</p>
        <p>Su reserva en <strong>Camaleón Alquiler y Eventos</strong> ha sido registrada exitosamente.</p>

        <table style="width: 100%%; border-collapse: collapse; margin-top: 20px;">
          <tr>
            <td style="padding: 10px; border: 1px solid #ddd;"><strong>Fecha</strong></td>
            <td style="padding: 10px; border: 1px solid #ddd;">%s</td>
          </tr>
          <tr>
            <td style="padding: 10px; border: 1px solid #ddd;"><strong>Hora</strong></td>
            <td style="padding: 10px; border: 1px solid #ddd;">%s</td>
          </tr>
          <tr>
            <td style="padding: 10px; border: 1px solid #ddd;"><strong>Estado</strong></td>
            <td style="padding: 10px; border: 1px solid #ddd;">%s</td>
          </tr>
          <tr>
            <td style="padding: 10px; border: 1px solid #ddd;"> <strong>Total</strong></td>
            <td style="padding: 10px; border: 1px solid #ddd;">$%.2f</td>
          </tr>
          <tr>
            <td style="padding: 10px; border: 1px solid #ddd;"> <strong>Pagado</strong></td>
            <td style="padding: 10px; border: 1px solid #ddd;">$%.2f</td>
          </tr>
          <tr>
            <td style="padding: 10px; border: 1px solid #ddd;"> <strong>Deuda</strong></td>
            <td style="padding: 10px; border: 1px solid #ddd;">$%.2f</td>
          </tr>
        </table>

        <p style="margin-top: 20px;">Gracias por confiar en nosotros.<br>¡Esperamos que disfrute su evento!</p>
        <hr>
        <p style="font-size: 0.8em; color: #888;">Camaleón Alquiler y Eventos &copy; 2025</p>
      </div>
    </body>
    </html>
    """.formatted(nombreUsuario, fecha, hora, estado, total, pagado, deuda);

                // Enviar el correo
                String estadoEnvio = "PENDIENTE";
                try {
                    selectCorreo(correoDestino, "Confirmación de Reserva - Camaleón", mensaje);
                    estadoEnvio = "ENVIADA";
                    System.out.println("Correo enviado a: " + correoDestino);
                } catch (MessagingException e) {
                    estadoEnvio = "FALLIDA";
                    System.err.println("Error al enviar correo: " + e.getMessage());
                }

                // Registrar la notificación en la base de datos
                String mensajeNotificacion = "Reserva #" + idReserva + " " + estado;
                insertNotificacion(con, idUsuario, mensajeNotificacion, estadoEnvio);
                
            } else {
                System.err.println("No se encontró correo o usuario para el ID: " + idUsuario);
                insertNotificacion(con, idUsuario, "Intento fallido de notificar reserva #" + idReserva, "FALLIDA");
            }

        } catch (Exception e) {
            System.err.println("Error al enviar correo de reserva: " + e.getMessage());
            e.printStackTrace();
        }
    }

    public void insertNotificacion(Connection con, int idUsuario, String mensaje, String estado) {
        try {
            // Usando el procedimiento almacenado
            CallableStatement cs = con.prepareCall("{CALL SP_InsertarNotificacion(?, ?, ?, ?, ?, ?)}");
            cs.setDate(1, Date.valueOf(LocalDate.now()));
            cs.setTime(2, Time.valueOf(LocalTime.now()));
            cs.setString(3, mensaje);
            cs.setString(4, estado);
            cs.setInt(5, idUsuario);
            cs.setInt(6, 1); // Asumiendo que 1 es el ID para correo electrónico en la tabla canalnotificacion
            cs.execute();
            cs.close();
            
            System.out.println("Notificación registrada correctamente para el usuario " + idUsuario);
        } catch (SQLException e) {
            System.err.println("Error al registrar notificación: " + e.getMessage());
            e.printStackTrace();
        }
    }

    private void selectCorreo(String destinatario, String asunto, String mensajeHTML) throws MessagingException {
        final String remitente = "csalazarn18@gmail.com";
        final String clave = "mlxnwrqsqddvebxo"; // Clave de aplicación

        Properties props = new Properties();
        props.put("mail.smtp.auth", "true");
        props.put("mail.smtp.starttls.enable", "true");
        props.put("mail.smtp.host", "smtp.gmail.com");
        props.put("mail.smtp.port", "587");

        Session session = Session.getInstance(props, new Authenticator() {
            protected PasswordAuthentication getPasswordAuthentication() {
                return new PasswordAuthentication(remitente, clave);
            }
        });

        Message mensaje = new MimeMessage(session);
        mensaje.setFrom(new InternetAddress(remitente));
        mensaje.setRecipient(Message.RecipientType.TO, new InternetAddress(destinatario));
        mensaje.setSubject(asunto);

        // Enviar el contenido como HTML para que el correo se muestre correctamente
        mensaje.setContent(mensajeHTML, "text/html; charset=utf-8");

        Transport.send(mensaje);
    }
}