package Controlador;

import jakarta.mail.*;
import jakarta.mail.internet.*;
import java.util.Properties;
import java.sql.*;
import javax.sql.DataSource;
import java.text.SimpleDateFormat;
import logica.Factura;

public class EmailService {
    private static final String SMTP_HOST = "smtp.gmail.com";
    private static final int SMTP_PORT = 587;
    private static final String EMAIL_USERNAME = "camaleonacademy@gmail.com";
    private static final String EMAIL_PASSWORD = "cofkqsyrncvfepbv";
    
    private final DataSource dataSource;
    
    public EmailService(DataSource dataSource) {
        this.dataSource = dataSource;
    }
    
    public void enviarFactura(Factura factura, String emailUsuario) {
        if (emailUsuario == null || emailUsuario.trim().isEmpty()) {
            System.err.println("No se puede enviar factura: email de usuario no proporcionado");
            return;
        }
        
        if (factura == null) {
            System.err.println("No se puede enviar factura: objeto factura es nulo");
            return;
        }
        
        System.out.println("Preparando para enviar factura a: " + emailUsuario);
        enviarCorreo(emailUsuario, construirContenidoUsuario(factura), 
                   "Factura de su reserva #" + factura.fkidPago);
        enviarCorreoAAdministradores(construirContenidoAdmin(factura), 
                   "Nueva factura generada #" + factura.fkidPago);
    }
    
    void enviarCorreo(String destinatario, String contenido, String asunto) {
        if (destinatario == null || destinatario.trim().isEmpty()) {
            System.err.println("Destinatario no válido para correo");
            return;
        }

        try {
            System.out.println("Configurando propiedades SMTP...");
            Properties props = new Properties();
            props.put("mail.smtp.host", SMTP_HOST);
            props.put("mail.smtp.port", SMTP_PORT);
            props.put("mail.smtp.auth", "true");
            props.put("mail.smtp.starttls.enable", "true");
            props.put("mail.smtp.ssl.trust", SMTP_HOST);
            props.put("mail.smtp.ssl.protocols", "TLSv1.2");
            props.put("mail.smtp.timeout", "5000");
            props.put("mail.smtp.connectiontimeout", "5000");

            System.out.println("Creando sesión...");
            Session session = Session.getInstance(props, new Authenticator() {
                protected PasswordAuthentication getPasswordAuthentication() {
                    return new PasswordAuthentication(EMAIL_USERNAME, EMAIL_PASSWORD);
                }
            });

            System.out.println("Creando mensaje...");
            Message message = new MimeMessage(session);
            message.setFrom(new InternetAddress(EMAIL_USERNAME));
            message.setRecipients(Message.RecipientType.TO, InternetAddress.parse(destinatario));
            message.setSubject(asunto);
            message.setContent(contenido, "text/html; charset=utf-8");

            System.out.println("Enviando mensaje a " + destinatario + "...");
            Transport.send(message);
            System.out.println("Correo enviado exitosamente a " + destinatario);
        } catch (Exception e) {
            System.err.println("Error detallado al enviar correo a " + destinatario + ":");
            e.printStackTrace();
        }
    }
    
    private void enviarCorreoAAdministradores(String contenido, String asunto) {
        System.out.println("Buscando emails de administradores...");
        try (Connection con = dataSource.getConnection()) {
            String sql = "SELECT correousuario FROM usuario WHERE fkidrol = 1 AND estadousuario = 'ACTIVO'";
            try (PreparedStatement ps = con.prepareStatement(sql)) {
                ResultSet rs = ps.executeQuery();
                int count = 0;
                while (rs.next()) {
                    String emailAdmin = rs.getString("correousuario"); // Cambiado de "email" a "correousuario"
                    if (emailAdmin != null && !emailAdmin.trim().isEmpty()) {
                        enviarCorreo(emailAdmin, contenido, asunto);
                        count++;
                    }
                }
                System.out.println("Correos enviados a " + count + " administradores");
            }
        } catch (SQLException e) {
            System.err.println("Error obteniendo emails de administradores:");
            e.printStackTrace();
        }
    }
    
    private String construirContenidoUsuario(Factura factura) {
        SimpleDateFormat dateFormat = new SimpleDateFormat("dd/MM/yyyy HH:mm:ss");
        String fechaFactura = dateFormat.format(factura.fechaEmisionFactura);

        return String.format("""
            <html>
                <head>
                    <style>
                        body { font-family: Arial, sans-serif; line-height: 1.6; }
                        .container { max-width: 600px; margin: 0 auto; padding: 20px; }
                        .header { background-color: #15b5b0; color: white; padding: 10px; text-align: center; }
                        .content { padding: 20px; }
                        table { width: 100%%; border-collapse: collapse; margin: 20px 0; }
                        th, td { border: 1px solid #ddd; padding: 8px; text-align: left; }
                        th { background-color: #f2f2f2; }
                    </style>
                </head>
                <body>
                    <div class="container">
                        <div class="header">
                            <h1>Camaleon Reservas</h1>
                        </div>
                        <div class="content">
                            <h2>Estimado cliente,</h2>
                            <p>Gracias por su reserva. Aquí están los detalles de su factura:</p>
                            <table>
                                <tr><th>Número de Factura</th><td>%d</td></tr>
                                <tr><th>Fecha</th><td>%s</td></tr>
                                <tr><th>Total Factura</th><td>$%,.2f</td></tr>
                                <tr><th>Monto Pagado</th><td>$%,.2f</td></tr>
                                <tr><th>Estado</th><td>%s</td></tr>
                            </table>
                            <p>Para cualquier consulta, no dude en contactarnos.</p>
                        </div>
                    </div>
                </body>
            </html>
            """, factura.fkidPago, fechaFactura, factura.totalFactura, 
            factura.pagoFactura, factura.estadoFactura);
    }
    
    private String construirContenidoAdmin(Factura factura) {
        SimpleDateFormat dateFormat = new SimpleDateFormat("dd/MM/yyyy HH:mm:ss");
        String fechaFactura = dateFormat.format(factura.fechaEmisionFactura);

        return String.format("""
            <html>
                <head>
                    <style>
                        body { font-family: Arial, sans-serif; line-height: 1.6; }
                        .container { max-width: 600px; margin: 0 auto; padding: 20px; }
                        .header { background-color: #15b5b0; color: white; padding: 10px; text-align: center; }
                        .content { padding: 20px; }
                        table { width: 100%%; border-collapse: collapse; margin: 20px 0; }
                        th, td { border: 1px solid #ddd; padding: 8px; text-align: left; }
                        th { background-color: #f2f2f2; }
                    </style>
                </head>
                <body>
                    <div class="container">
                        <div class="header">
                            <h1>Camaleon Reservas</h1>
                        </div>
                        <div class="content">
                            <h2>Notificación de Nueva Factura</h2>
                            <p>Se ha generado una nueva factura en el sistema:</p>
                            <table>
                                <tr><th>Número de Factura</th><td>%d</td></tr>
                                <tr><th>Fecha</th><td>%s</td></tr>
                                <tr><th>Total Factura</th><td>$%,.2f</td></tr>
                                <tr><th>Monto Pagado</th><td>$%,.2f</td></tr>
                                <tr><th>Estado</th><td>%s</td></tr>
                            </table>
                        </div>
                    </div>
                </body>
            </html>
            """, factura.fkidPago, fechaFactura, factura.totalFactura, 
            factura.pagoFactura, factura.estadoFactura);
    }
}