package Controlador;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;
import java.io.PrintWriter;
import logica.Tipoevento;
import interfaces.ITipoevento;

@WebServlet("/tipoevento")
public class TipoEventoServlet extends HttpServlet {
    
    private ITipoevento etipoEvento = new Tipoevento();
    
    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response) 
            throws ServletException, IOException {
        String action = request.getParameter("action");
        String idEvento = request.getParameter("id");
        
        // Si no hay acción específica o es "mostrar", mostrar el formulario
        if (action == null || action.isEmpty() || action.equals("mostrar")) {
            showEventoForm(response, null, null, null, null);
            return;
        }
        
        // Si es buscar, buscar el evento
        if (action.equals("buscar") && idEvento != null && !idEvento.isEmpty()) {
            buscarEvento(response, idEvento);
            return;
        }
    }
    
    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        String action = request.getParameter("action");
        String idEvento = request.getParameter("idEvento");
        String nombreEvento = request.getParameter("nombreEvento");
        String descripcionEvento = request.getParameter("descripcionEvento");
        String estadoEvento = request.getParameter("estadoEvento");
        
        try {
            // Seleccionar la acción a realizar
            if (action == null || action.isEmpty()) {
                showEventoForm(response, null, null, null, "Error: No se especificó una acción");
                return;
            }
            
            String mensaje = null;
            
            switch (action) {
                case "agregar":
                    mensaje = etipoEvento.registrartipoEvento(nombreEvento, descripcionEvento);
                    showEventoForm(response, nombreEvento, descripcionEvento, "ACTIVO", mensaje);
                    break;
                case "actualizar":
                    mensaje = etipoEvento.actualizartipoEvento(idEvento, nombreEvento, descripcionEvento, estadoEvento);
                    buscarEvento(response, idEvento); // Recargamos el evento actualizado
                    break;
                case "eliminar":
                    mensaje = etipoEvento.eliminartipoEvento(idEvento);
                    showEventoForm(response, null, null, null, mensaje);
                    break;
                case "buscar":
                    buscarEvento(response, nombreEvento);
                    break;
                default:
                    showEventoForm(response, null, null, null, "Acción no válida");
                    break;
            }
        } catch (Exception e) {
            e.printStackTrace();
            showEventoForm(response, null, null, null, "Error en el sistema: " + e.getMessage());
        }
    }

    private void buscarEvento(HttpServletResponse response, String busqueda) throws IOException {
        Tipoevento tipoEvento = etipoEvento.buscartipoEvento(busqueda);
        String mensaje = null;
        String nombre = null;
        String descripcion = null;
        String estado = null;
        String idEvento = null;
        
        if (tipoEvento != null) {
            idEvento = String.valueOf(tipoEvento.pkidtipoevento);
            nombre = tipoEvento.nombretipoevento;
            descripcion = tipoEvento.descripciontipoevento;
            estado = tipoEvento.estadotipoevento;
        } else {
            mensaje = "No se encontró el tipo de evento.";
        }
        
        showEventoForm(response, nombre, descripcion, estado, mensaje, idEvento);
    }
    
    // Método auxiliar para mostrar el formulario de gestión de eventos con ID oculto
    private void showEventoForm(HttpServletResponse response, String nombre, String descripcion, String estado, String mensaje) throws IOException {
        showEventoForm(response, nombre, descripcion, estado, mensaje, null);
    }
    
    // Método auxiliar para mostrar el formulario de gestión de eventos
    private void showEventoForm(HttpServletResponse response, String nombre, String descripcion, String estado, String mensaje, String idEvento) throws IOException {
        response.setContentType("text/html;charset=UTF-8");
        try (PrintWriter out = response.getWriter()) {
            out.println("<!DOCTYPE html>");
            out.println("<html lang=\"es\">");
            out.println("<head>");
            out.println("  <meta charset=\"UTF-8\">");
            out.println("  <meta name=\"viewport\" content=\"width=device-width, initial-scale=1.0\">");
            out.println("  <title>Tipo de Evento | Camaleon Reserva</title>");
            out.println("  <style>");
            out.println("    * {");
            out.println("      margin: 0;");
            out.println("      padding: 0;");
            out.println("      box-sizing: border-box;");
            out.println("      font-family: 'Segoe UI', Tahoma, Geneva, Verdana, sans-serif;");
            out.println("    }");
            out.println("    body {");
            out.println("      background-color: #f5f5f5;");
            out.println("      min-height: 100vh;");
            out.println("      display: flex;");
            out.println("      justify-content: center;");
            out.println("      align-items: center;");
            out.println("      padding: 20px;");
            out.println("    }");
            out.println("    .event-container {");
            out.println("      background: white;");
            out.println("      border-radius: 10px;");
            out.println("      box-shadow: 0 5px 15px rgba(0,0,0,0.1);");
            out.println("      width: 100%;");
            out.println("      max-width: 400px;");
            out.println("      padding: 30px 30px;");
            out.println("      text-align: center;");
            out.println("    }");
            out.println("    .title {");
            out.println("      font-size: 24px;");
            out.println("      font-weight: bold;");
            out.println("      margin-bottom: 20px;");
            out.println("      color: #333;");
            out.println("    }");
            out.println("    .search-bar {");
            out.println("      display: flex;");
            out.println("      justify-content: center;");
            out.println("      margin-bottom: 20px;");
            out.println("      gap: 10px;");
            out.println("    }");
            out.println("    .search-bar input {");
            out.println("      width: 200px;");
            out.println("      padding: 8px 12px;");
            out.println("      border: 1px solid #ddd;");
            out.println("      border-radius: 6px;");
            out.println("      font-size: 14px;");
            out.println("    }");
            out.println("    .search-bar button {");
            out.println("      background-color: #15b5b0;");
            out.println("      border: none;");
            out.println("      padding: 8px;");
            out.println("      border-radius: 6px;");
            out.println("      cursor: pointer;");
            out.println("    }");
            out.println("    .search-bar img {");
            out.println("      width: 16px;");
            out.println("      height: 16px;");
            out.println("    }");
            out.println("    .form-group {");
            out.println("      margin-bottom: 15px;");
            out.println("      text-align: left;");
            out.println("    }");
            out.println("    label {");
            out.println("      display: block;");
            out.println("      font-size: 14px;");
            out.println("      color: #555;");
            out.println("      margin-bottom: 5px;");
            out.println("    }");
            out.println("    input[type=\"text\"], select {");
            out.println("      width: 100%;");
            out.println("      padding: 10px;");
            out.println("      border: 1px solid #ddd;");
            out.println("      border-radius: 6px;");
            out.println("      font-size: 14px;");
            out.println("    }");
            out.println("    .status {");
            out.println("      margin-top: 20px;");
            out.println("      font-size: 18px;");
            out.println("      font-weight: bold;");
            out.println("      color: #15b5b0;");
            out.println("    }");
            out.println("    .message {");
            out.println("      margin: 15px 0;");
            out.println("      padding: 10px;");
            out.println("      border-radius: 6px;");
            out.println("      font-size: 14px;");
            out.println("      background-color: #f9f9f9;");
            out.println("      border: 1px solid #ddd;");
            out.println("    }");
            out.println("    .message.error {");
            out.println("      color: #c0392b;");
            out.println("      background-color: #fdeaea;");
            out.println("      border-color: #f5b7b1;");
            out.println("    }");
            out.println("    .message.success {");
            out.println("      color: #27ae60;");
            out.println("      background-color: #eafaf1;");
            out.println("      border-color: #a9dfbf;");
            out.println("    }");
            out.println("    .button-group {");
            out.println("      display: flex;");
            out.println("      justify-content: center;");
            out.println("      gap: 20px;");
            out.println("      margin-top: 30px;");
            out.println("    }");
            out.println("    .button-blue {");
            out.println("      background-color: #15b5b0;");
            out.println("      color: white;");
            out.println("      border: none;");
            out.println("      border-radius: 6px;");
            out.println("      padding: 10px 20px;");
            out.println("      font-size: 14px;");
            out.println("      cursor: pointer;");
            out.println("      transition: background-color 0.3s;");
            out.println("    }");
            out.println("    .button-blue:hover {");
            out.println("      background-color: #109e99;");
            out.println("    }");
            out.println("  </style>");
            out.println("</head>");
            out.println("<body>");
            out.println("  <div class=\"event-container\">");
            out.println("    <div class=\"title\">Tipo de Evento</div>");
            
            // Formulario de búsqueda
            out.println("    <form action=\"tipoevento\" method=\"get\" class=\"search-bar\">");
            out.println("      <input type=\"hidden\" name=\"action\" value=\"buscar\">");
            out.println("      <input type=\"text\" name=\"id\" placeholder=\"Buscar tipo de evento\" required>");
            out.println("      <button type=\"submit\"><img src=\"https://cdn-icons-png.flaticon.com/512/622/622669.png\" alt=\"Buscar\"></button>");
            out.println("    </form>");
            
            // Mensaje de resultado (éxito o error)
            if (mensaje != null && !mensaje.isEmpty()) {
                String messageClass = mensaje.toLowerCase().contains("error") ? "error" : "success";
                out.println("    <div class=\"message " + messageClass + "\">" + mensaje + "</div>");
            }
            
            // Formulario principal - Utilizo un solo formulario en lugar de múltiples
            out.println("    <form action=\"tipoevento\" method=\"post\" id=\"eventoForm\">");
            out.println("      <input type=\"hidden\" name=\"action\" id=\"formAction\" value=\"agregar\">");
            if (idEvento != null && !idEvento.isEmpty()) {
                out.println("      <input type=\"hidden\" name=\"idEvento\" id=\"idEventoHidden\" value=\"" + idEvento + "\">");
            }
            
            out.println("      <div class=\"form-group\">");
            out.println("        <label for=\"nombreEvento\">Nombre de Tipo de Evento</label>");
            out.println("        <input type=\"text\" id=\"nombreEvento\" name=\"nombreEvento\" value=\"" + (nombre != null ? nombre : "") + "\">");
            out.println("      </div>");
            
            out.println("      <div class=\"form-group\">");
            out.println("        <label for=\"descripcionEvento\">Descripción de Tipo de Evento</label>");
            out.println("        <input type=\"text\" id=\"descripcionEvento\" name=\"descripcionEvento\" value=\"" + (descripcion != null ? descripcion : "") + "\">");
            out.println("      </div>");
            
            if (estado != null && !estado.isEmpty()) {
                out.println("      <div class=\"form-group\">");
                out.println("        <label for=\"estadoEvento\">Estado</label>");
                out.println("        <select id=\"estadoEvento\" name=\"estadoEvento\">");
                out.println("          <option value=\"ACTIVO\"" + (estado.equalsIgnoreCase("ACTIVO") ? " selected" : "") + ">ACTIVO</option>");
                out.println("          <option value=\"INACTIVO\"" + (estado.equalsIgnoreCase("INACTIVO") ? " selected" : "") + ">INACTIVO</option>");
                out.println("        </select>");
                out.println("      </div>");
                
                out.println("      <div class=\"status\">" + estado + "</div>");
            }
            
            // Botones de acción (un solo formulario con JavaScript para cambiar la acción)
            out.println("      <div class=\"button-group\">");
            out.println("        <button type=\"button\" class=\"button-blue\" onclick=\"document.getElementById('formAction').value='eliminar'; document.getElementById('eventoForm').submit();\">Eliminar</button>");
            out.println("        <button type=\"button\" class=\"button-blue\" onclick=\"document.getElementById('formAction').value='agregar'; document.getElementById('eventoForm').submit();\">Agregar</button>");
            out.println("        <button type=\"button\" class=\"button-blue\" onclick=\"document.getElementById('formAction').value='actualizar'; document.getElementById('eventoForm').submit();\">Actualizar</button>");
            out.println("      </div>");
            out.println("    </form>");
            
            out.println("  </div>");
            out.println("</body>");
            out.println("</html>");
        }
    }
}