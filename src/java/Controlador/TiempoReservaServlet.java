package Controlador;

import com.mongodb.MongoClient;
import com.mongodb.client.MongoCollection;
import com.mongodb.client.MongoDatabase;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.*;
import java.io.IOException;
import java.io.PrintWriter;
import java.time.LocalDate;
import org.bson.Document;

@WebServlet("/tiempo-reserva")
public class TiempoReservaServlet extends HttpServlet {

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {

        HttpSession session = request.getSession(false);
        if (session == null || session.getAttribute("nombreUsuario") == null) {
            response.sendRedirect("login");
            return;
        }

        String nombreUsuario = (String) session.getAttribute("nombreUsuario");
        Integer cedulaUsuario = (Integer) session.getAttribute("cedulaUsuario");
        LocalDate hoy = LocalDate.now();

        // Obtener URL de la imagen de perfil
        String imagenPerfilUrl = obtenerImagenPerfilDeMongoDB(cedulaUsuario);
        if (imagenPerfilUrl == null) {
            imagenPerfilUrl = "https://cdn-icons-png.flaticon.com/512/149/149071.png"; // Imagen por defecto
        }

        response.setContentType("text/html;charset=UTF-8");
        PrintWriter out = response.getWriter();

        out.println("<!DOCTYPE html><html lang='es'><head><meta charset='UTF-8'>");
        out.println("<meta name='viewport' content='width=device-width, initial-scale=1.0'>");
        out.println("<title>Tiempo de Reserva | Camaleon Reserva</title>");
        out.println("<link href=\"https://cdn.jsdelivr.net/npm/bootstrap@5.3.0/dist/css/bootstrap.min.css\" rel=\"stylesheet\">");
        out.println("<style>");
        out.println("* { margin: 0; padding: 0; box-sizing: border-box; font-family: 'Segoe UI', Tahoma, Geneva, Verdana, sans-serif; }");
        out.println("body { background-color: #f5f5f5; min-height: 100vh; display: flex; justify-content: center; align-items: center; padding: 20px; }");
        out.println(".reservation-container { background: white; border-radius: 10px; box-shadow: 0 5px 15px rgba(0, 0, 0, 0.1); width: 100%; max-width: 1000px; padding: 30px 40px; }");
        out.println(".top-bar { display: flex; justify-content: space-between; align-items: center; margin-bottom: 30px; }");
        out.println(".left-logo { display: flex; align-items: center; gap: 10px; }");
        out.println(".logo-container { background-color: #15b5b0; border-radius: 50%; width: 80px; height: 80px; display: flex; align-items: center; justify-content: center; padding: 10px; }");
        out.println(".logo { width: 100%; height: auto; }");
        out.println(".title { font-size: 24px; font-weight: bold; color: #333; text-align: center; width: 100%; margin-top: 10px; }");
        out.println(".user-section { display: flex; align-items: center; gap: 15px; }");
        out.println(".user-section img { width: 24px; height: 24px; object-fit: contain; }");
        out.println(".profile-pic { width: 40px; height: 40px; border: 2px solid #15b5b0; border-radius: 50%; object-fit: cover; }");
        out.println(".user-name { font-size: 14px; color: #333; }");
        out.println(".reservation-form { margin-top: 30px; }");
        out.println(".form-grid { display: grid; grid-template-columns: 1fr 1fr; gap: 20px; margin-bottom: 30px; }");
        out.println(".input-group { text-align: left; }");
        out.println("label { display: block; margin-bottom: 8px; color: #555; font-size: 14px; }");
        out.println("input[type='date'], select { width: 100%; padding: 12px 15px; border: 1px solid #ddd; border-radius: 6px; font-size: 15px; outline: none; transition: border-color 0.3s; }");
        out.println("input:focus, select:focus { border-color: #15b5b0; }");
        out.println(".button { background-color: #15b5b0; color: white; border: none; border-radius: 6px; padding: 14px 20px; width: 200px; font-size: 16px; cursor: pointer; transition: background-color 0.3s; display: block; margin: 20px auto 0; }");
        out.println(".button:hover { background-color: #109e99; }");
        out.println(".error-message { color: #dc3545; text-align: center; margin-bottom: 15px; }");
        out.println("</style></head><body><div class='reservation-container'>");

        out.println("<div class='top-bar'>");
        out.println("<div class='left-logo'><div class='logo-container'>");
        out.println("<img src='https://res.cloudinary.com/dcrodhq5j/image/upload/v1744199194/opqpgnxi48r6rk1n6jof.png' alt='Logo' class='logo'></div></div>");

        out.println("<div class='user-section'>");
        out.println("<a href='notificaciones'><img src='https://cdn-icons-png.flaticon.com/512/561/561127.png' alt='Correo'></a>");
        out.println("<a href='mis-reservas'><img src='https://cdn-icons-png.flaticon.com/512/1170/1170678.png' alt='Carrito'></a>");
        out.println("<a href='perfil'><img src='" + imagenPerfilUrl + "' alt='Perfil' class='profile-pic' onerror=\"this.src='https://cdn-icons-png.flaticon.com/512/149/149071.png'\"></a>");
        out.println("<div class='user-name'>" + nombreUsuario + "</div></div></div>");

        out.println("<div class='title'>TIEMPO DE RESERVA</div>");
        
        String error = request.getParameter("error");
        if (error != null) {
            if (error.equals("fecha-obligatoria")) {
                out.println("<div class='error-message'>Las fechas son obligatorias.</div>");
            } else if (error.equals("fecha-invalida")) {
                out.println("<div class='error-message'>Las fechas seleccionadas no son válidas.</div>");
            } else if (error.equals("fecha-fin-antes")) {
                out.println("<div class='error-message'>La fecha de fin no puede ser anterior a la fecha de inicio.</div>");
            }
        }
        
        out.println("<form class='reservation-form' method='post' action='tiempo-reserva'>");
        out.println("<div class='form-grid'><div class='input-group'>");
        out.println("<label for='fechainicoreserva'>Fecha de inicio de la reserva</label>");
        out.println("<input type='date' id='fechainicoreserva' name='fechainicoreserva' min='" + hoy + "' required></div>");
        out.println("<div class='input-group'><label for='fechafinreserva'>Fecha de fin de la reserva</label>");
        out.println("<input type='date' id='fechafinreserva' name='fechafinreserva' min='" + hoy + "' required></div></div>");

        out.println("<div class='form-grid'><div class='input-group'>");
        out.println("<label for='horainioreserva'>Hora de inicio</label>");
        out.println("<select name='horainioreserva' id='horainioreserva' required>");
        
        for (int hour = 0; hour < 24; hour++) {
            String formattedHour = String.format("%02d:00:00", hour);
            String displayHour = hour == 0 ? "12:00 AM" : 
                              hour < 12 ? hour + ":00 AM" : 
                              hour == 12 ? "12:00 PM" : 
                              (hour - 12) + ":00 PM";
            out.println("<option value='" + formattedHour + "'>" + displayHour + "</option>");
        }
        
        out.println("</select></div>");
        out.println("<div class='input-group'><label for='horafinreserva'>Hora de fin</label>");
        out.println("<select name='horafinreserva' id='horafinreserva' required>");
        
        for (int hour = 0; hour < 24; hour++) {
            String formattedHour = String.format("%02d:00:00", hour);
            String displayHour = hour == 0 ? "12:00 AM" : 
                              hour < 12 ? hour + ":00 AM" : 
                              hour == 12 ? "12:00 PM" : 
                              (hour - 12) + ":00 PM";
            out.println("<option value='" + formattedHour + "'>" + displayHour + "</option>");
        }
        
        out.println("</select></div></div>");

        out.println("<div style='text-align:center;'>");
        out.println("<button type='submit' class='button'>Realizar Reserva</button></div></form>");
        
        out.println("<script>");
        out.println("document.getElementById('fechainicoreserva').addEventListener('change', function() {");
        out.println("  document.getElementById('fechafinreserva').setAttribute('min', this.value);");
        out.println("});");
        out.println("</script>");
        
        out.println("</div></body></html>");
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        
        HttpSession session = request.getSession(false);
        if (session == null || session.getAttribute("nombreUsuario") == null) {
            response.sendRedirect("login");
            return;
        }

        String fechaInicio = request.getParameter("fechainicoreserva");
        String fechaFin = request.getParameter("fechafinreserva");
        String horaInicio = request.getParameter("horainioreserva");
        String horaFin = request.getParameter("horafinreserva");

        if (fechaInicio == null || fechaFin == null || fechaInicio.isEmpty() || fechaFin.isEmpty() ||
            horaInicio == null || horaFin == null || horaInicio.isEmpty() || horaFin.isEmpty()) {
            response.sendRedirect("tiempo-reserva?error=fecha-obligatoria");
            return;
        }

        LocalDate fechaInicioDate = LocalDate.parse(fechaInicio);
        LocalDate fechaFinDate = LocalDate.parse(fechaFin);
        LocalDate hoy = LocalDate.now();

        if (fechaInicioDate.isBefore(hoy) || fechaFinDate.isBefore(hoy)) {
            response.sendRedirect("tiempo-reserva?error=fecha-invalida");
            return;
        }

        if (fechaFinDate.isBefore(fechaInicioDate)) {
            response.sendRedirect("tiempo-reserva?error=fecha-fin-antes");
            return;
        }

        String fechaHoraInicio = fechaInicio + " " + horaInicio;
        String fechaHoraFin = fechaFin + " " + horaFin;

        session.setAttribute("fechaHoraInicio", fechaHoraInicio);
        session.setAttribute("fechaHoraFin", fechaHoraFin);

        response.sendRedirect("catalogo");
    }

    private String obtenerImagenPerfilDeMongoDB(Integer cedulaUsuario) {
        if (cedulaUsuario == null) {
            return null;
        }

        MongoClient mongoClient = null;
        try {
            mongoClient = new MongoClient("localhost", 27017);
            MongoDatabase database = mongoClient.getDatabase("imagenes");
            MongoCollection<Document> userImages = database.getCollection("user_profiles");
            
            Document imageDoc = userImages.find(new Document("user_id", cedulaUsuario)).first();
            if (imageDoc != null) {
                String fileName = imageDoc.getString("file_name");
                return "imagen-perfil?cedula=" + cedulaUsuario + "&file=" + fileName;
            }
        } catch (Exception e) {
            e.printStackTrace();
        } finally {
            if (mongoClient != null) {
                mongoClient.close();
            }
        }
        return null;
    }
}