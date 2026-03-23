package Controlador;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;
import java.io.PrintWriter;
import logica.EstadoReserva;
import interfaces.IEstadoReserva;

@WebServlet("/estadoreserva")
public class EstadoReservaServlet extends HttpServlet {
    
    private IEstadoReserva estadoReservaDAO = new EstadoReserva();
    
    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response) 
            throws ServletException, IOException {
        String action = request.getParameter("action");
        String idEstado = request.getParameter("id");
        
        if (action == null || action.isEmpty() || action.equals("mostrar")) {
            showEstadoForm(response, null, null, null);
            return;
        }
        
        if (action.equals("buscar") && idEstado != null && !idEstado.isEmpty()) {
            buscarEstado(response, idEstado);
            return;
        }
    }
    
    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        String action = request.getParameter("action");
        String idEstado = request.getParameter("idEstado");
        String nombreEstado = request.getParameter("nombreEstado");
        String descripcionEstado = request.getParameter("descripcionEstado");
        
        try {
            if (action == null || action.isEmpty()) {
                showEstadoForm(response, null, null, "Error: No se especificó una acción");
                return;
            }
            
            switch (action) {
                case "agregar":
                    agregarEstado(response, nombreEstado, descripcionEstado);
                    break;
                case "actualizar":
                    actualizarEstado(response, idEstado, nombreEstado, descripcionEstado);
                    break;
                case "eliminar":
                    eliminarEstado(response, idEstado);
                    break;
                case "buscar":
                    buscarEstado(response, nombreEstado);
                    break;
                default:
                    showEstadoForm(response, null, null, "Acción no válida");
                    break;
            }
        } catch (Exception e) {
            e.printStackTrace();
            showEstadoForm(response, null, null, "Error en el sistema: " + e.getMessage());
        }
    }

    private void buscarEstado(HttpServletResponse response, String busqueda) throws IOException {
        String mensaje = null;
        String nombre = null;
        String descripcion = null;
        String idEstado = null;
        
        try {
            EstadoReserva estado = estadoReservaDAO.buscarEstado(busqueda);
            
            if (estado != null) {
                idEstado = String.valueOf(estado.pkidestadoreserva);
                nombre = estado.nombreestadoreserva;
                descripcion = estado.descripcionestadoreserva;
            } else {
                mensaje = "No se encontró el estado de reserva.";
            }
        } catch (Exception e) {
            e.printStackTrace();
            mensaje = "Error al buscar el estado de reserva: " + e.getMessage();
        }
        
        showEstadoForm(response, nombre, descripcion, mensaje, idEstado);
    }

    private void agregarEstado(HttpServletResponse response, String nombreEstado, String descripcionEstado) throws IOException {
        String mensaje = null;
        
        if (nombreEstado == null || nombreEstado.trim().isEmpty() || 
            descripcionEstado == null || descripcionEstado.trim().isEmpty()) {
            showEstadoForm(response, nombreEstado, descripcionEstado, "Todos los campos son obligatorios");
            return;
        }
        
        try {
            // Verificar si ya existe un estado con ese nombre
            if (estadoReservaDAO.buscarexisteEstado(nombreEstado)) {
                showEstadoForm(response, nombreEstado, descripcionEstado, "Ya existe un estado de reserva con ese nombre");
                return;
            }
            
            EstadoReserva nuevoEstado = estadoReservaDAO.crearEstado(nombreEstado, descripcionEstado);
            
            if (nuevoEstado != null) {
                mensaje = "Estado de reserva agregado correctamente";
                // Limpiar los campos después de agregar exitosamente
                nombreEstado = "";
                descripcionEstado = "";
            } else {
                mensaje = "No se pudo agregar el estado de reserva";
            }
        } catch (Exception e) {
            e.printStackTrace();
            mensaje = "Error al agregar el estado de reserva: " + e.getMessage();
        }
        
        showEstadoForm(response, nombreEstado, descripcionEstado, mensaje);
    }

    private void actualizarEstado(HttpServletResponse response, String idEstado, String nombreEstado, String descripcionEstado) throws IOException {
        String mensaje = null;
        
        if (idEstado == null || idEstado.trim().isEmpty()) {
            showEstadoForm(response, nombreEstado, descripcionEstado, "Se requiere el ID del estado de reserva para actualizar");
            return;
        }
        
        try {
            int id = Integer.parseInt(idEstado);
            
            // Verificar si el estado existe
            EstadoReserva estadoExistente = estadoReservaDAO.buscarEstadoPorId(id);
            if (estadoExistente == null) {
                showEstadoForm(response, nombreEstado, descripcionEstado, "No se encontró el estado de reserva con ID: " + idEstado);
                return;
            }
            
            // Si no se proporcionan nuevos valores, mantener los actuales
            if (nombreEstado == null || nombreEstado.trim().isEmpty()) {
                nombreEstado = estadoExistente.nombreestadoreserva;
            }
            if (descripcionEstado == null || descripcionEstado.trim().isEmpty()) {
                descripcionEstado = estadoExistente.descripcionestadoreserva;
            }
            
            boolean actualizado = estadoExistente.actualizarEstado(nombreEstado, descripcionEstado);
            
            if (actualizado) {
                mensaje = "Estado de reserva actualizado correctamente";
            } else {
                mensaje = "No se pudo actualizar el estado de reserva";
            }
        } catch (NumberFormatException e) {
            mensaje = "ID de estado inválido";
        } catch (Exception e) {
            e.printStackTrace();
            mensaje = "Error al actualizar el estado de reserva: " + e.getMessage();
        }
        
        showEstadoForm(response, nombreEstado, descripcionEstado, mensaje, idEstado);
    }

    private void eliminarEstado(HttpServletResponse response, String idEstado) throws IOException {
        String mensaje = null;
        
        if (idEstado == null || idEstado.trim().isEmpty()) {
            showEstadoForm(response, null, null, "Se requiere el ID del estado de reserva para eliminarlo");
            return;
        }
        
        try {
            int id = Integer.parseInt(idEstado);
            
            // Verificar si el estado puede ser eliminado
            if (!estadoReservaDAO.eliminarpuedeEliminarEstado(id)) {
                showEstadoForm(response, null, null, 
                        "No se puede eliminar el estado de reserva porque hay reservas con este estado");
                return;
            }
            
            boolean eliminado = estadoReservaDAO.eliminarEstado(id);
            
            if (eliminado) {
                mensaje = "Estado de reserva eliminado correctamente";
            } else {
                mensaje = "No se pudo eliminar el estado de reserva";
            }
        } catch (NumberFormatException e) {
            mensaje = "ID de estado inválido";
        } catch (Exception e) {
            e.printStackTrace();
            mensaje = "Error al eliminar el estado de reserva: " + e.getMessage();
        }
        
        showEstadoForm(response, null, null, mensaje);
    }
    
    private void showEstadoForm(HttpServletResponse response, String nombre, String descripcion, String mensaje) throws IOException {
        showEstadoForm(response, nombre, descripcion, mensaje, null);
    }
    
    private void showEstadoForm(HttpServletResponse response, String nombre, String descripcion, String mensaje, String idEstado) throws IOException {
        response.setContentType("text/html;charset=UTF-8");
        try (PrintWriter out = response.getWriter()) {
            out.println("<!DOCTYPE html>");
            out.println("<html lang=\"es\">");
            out.println("<head>");
            out.println("  <meta charset=\"UTF-8\">");
            out.println("  <meta name=\"viewport\" content=\"width=device-width, initial-scale=1.0\">");
            out.println("  <title>Estado Reserva | Camaleon Reserva</title>");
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
            out.println("    .estado-container {");
            out.println("      background: white;");
            out.println("      border-radius: 10px;");
            out.println("      box-shadow: 0 5px 15px rgba(0,0,0,0.1);");
            out.println("      width: 100%;");
            out.println("      max-width: 500px;");
            out.println("      padding: 30px;");
            out.println("    }");
            out.println("    .title {");
            out.println("      font-size: 24px;");
            out.println("      font-weight: bold;");
            out.println("      margin-bottom: 20px;");
            out.println("      color: #333;");
            out.println("      text-align: center;");
            out.println("    }");
            out.println("    .search-bar {");
            out.println("      display: flex;");
            out.println("      margin-bottom: 20px;");
            out.println("      gap: 10px;");
            out.println("    }");
            out.println("    .search-bar input {");
            out.println("      flex: 1;");
            out.println("      padding: 10px;");
            out.println("      border: 1px solid #ddd;");
            out.println("      border-radius: 6px;");
            out.println("      font-size: 14px;");
            out.println("    }");
            out.println("    .search-bar button {");
            out.println("      background-color: #15b5b0;");
            out.println("      color: white;");
            out.println("      border: none;");
            out.println("      padding: 0 15px;");
            out.println("      border-radius: 6px;");
            out.println("      cursor: pointer;");
            out.println("      display: flex;");
            out.println("      align-items: center;");
            out.println("      justify-content: center;");
            out.println("    }");
            out.println("    .search-bar button:hover {");
            out.println("      background-color: #109e99;");
            out.println("    }");
            out.println("    .form-group {");
            out.println("      margin-bottom: 20px;");
            out.println("    }");
            out.println("    label {");
            out.println("      display: block;");
            out.println("      font-size: 14px;");
            out.println("      color: #555;");
            out.println("      margin-bottom: 8px;");
            out.println("      font-weight: 500;");
            out.println("    }");
            out.println("    input[type=\"text\"], textarea {");
            out.println("      width: 100%;");
            out.println("      padding: 12px;");
            out.println("      border: 1px solid #ddd;");
            out.println("      border-radius: 6px;");
            out.println("      font-size: 14px;");
            out.println("    }");
            out.println("    input[type=\"text\"]:focus, textarea:focus {");
            out.println("      outline: none;");
            out.println("      border-color: #15b5b0;");
            out.println("      box-shadow: 0 0 0 2px rgba(21,181,176,0.2);");
            out.println("    }");
            out.println("    .message {");
            out.println("      margin: 15px 0;");
            out.println("      padding: 12px;");
            out.println("      border-radius: 6px;");
            out.println("      font-size: 14px;");
            out.println("      text-align: center;");
            out.println("    }");
            out.println("    .message.error {");
            out.println("      color: #d32f2f;");
            out.println("      background-color: #fdeaea;");
            out.println("      border: 1px solid #f5b7b1;");
            out.println("    }");
            out.println("    .message.success {");
            out.println("      color: #388e3c;");
            out.println("      background-color: #eafae9;");
            out.println("      border: 1px solid #a9dfbf;");
            out.println("    }");
            out.println("    .button-group {");
            out.println("      display: flex;");
            out.println("      gap: 10px;");
            out.println("      margin-top: 25px;");
            out.println("    }");
            out.println("    .button {");
            out.println("      flex: 1;");
            out.println("      padding: 12px;");
            out.println("      border: none;");
            out.println("      border-radius: 6px;");
            out.println("      font-size: 14px;");
            out.println("      font-weight: 500;");
            out.println("      cursor: pointer;");
            out.println("      transition: all 0.3s;");
            out.println("    }");
            out.println("    .button-blue {");
            out.println("      background-color: #15b5b0;");
            out.println("      color: white;");
            out.println("    }");
            out.println("    .button-blue:hover {");
            out.println("      background-color: #109e99;");
            out.println("    }");
            out.println("    .button-red {");
            out.println("      background-color: #f44336;");
            out.println("      color: white;");
            out.println("    }");
            out.println("    .button-red:hover {");
            out.println("      background-color: #d32f2f;");
            out.println("    }");
            out.println("    .button-green {");
            out.println("      background-color: #4caf50;");
            out.println("      color: white;");
            out.println("    }");
            out.println("    .button-green:hover {");
            out.println("      background-color: #388e3c;");
            out.println("    }");
            out.println("    .id-display {");
            out.println("      font-size: 14px;");
            out.println("      color: #666;");
            out.println("      margin-bottom: 15px;");
            out.println("      text-align: center;");
            out.println("    }");
            out.println("  </style>");
            out.println("</head>");
            out.println("<body>");
            out.println("  <div class=\"estado-container\">");
            out.println("    <div class=\"title\">Gestión de Estados de Reserva</div>");
            
            // Formulario de búsqueda
            out.println("    <form action=\"estadoreserva\" method=\"get\" class=\"search-bar\">");
            out.println("      <input type=\"hidden\" name=\"action\" value=\"buscar\">");
            out.println("      <input type=\"text\" name=\"id\" placeholder=\"ID o nombre del estado\" required>");
            out.println("      <button type=\"submit\">Buscar</button>");
            out.println("    </form>");
            
            // Mostrar mensaje si existe
            if (mensaje != null && !mensaje.isEmpty()) {
                String messageClass = mensaje.toLowerCase().contains("error") ? "error" : "success";
                out.println("    <div class=\"message " + messageClass + "\">" + mensaje + "</div>");
            }
            
            // Mostrar ID si existe
            if (idEstado != null && !idEstado.isEmpty()) {
                out.println("    <div class=\"id-display\">ID del Estado: " + idEstado + "</div>");
            }
            
            // Formulario principal
            out.println("    <form action=\"estadoreserva\" method=\"post\" id=\"estadoForm\">");
            out.println("      <input type=\"hidden\" name=\"action\" id=\"formAction\" value=\"agregar\">");
            if (idEstado != null && !idEstado.isEmpty()) {
                out.println("      <input type=\"hidden\" name=\"idEstado\" value=\"" + idEstado + "\">");
            }
            
            out.println("      <div class=\"form-group\">");
            out.println("        <label for=\"nombreEstado\">Nombre del Estado</label>");
            out.println("        <input type=\"text\" id=\"nombreEstado\" name=\"nombreEstado\" value=\"" + (nombre != null ? nombre : "") + "\" placeholder=\"Ej: Confirmada, Pendiente, Cancelada\">");
            out.println("      </div>");
            
            out.println("      <div class=\"form-group\">");
            out.println("        <label for=\"descripcionEstado\">Descripción</label>");
            out.println("        <input type=\"text\" id=\"descripcionEstado\" name=\"descripcionEstado\" value=\"" + (descripcion != null ? descripcion : "") + "\" placeholder=\"Descripción del estado\">");
            out.println("      </div>");
            
            // Botones de acción
            out.println("      <div class=\"button-group\">");
            out.println("        <button type=\"button\" class=\"button button-red\" onclick=\"setAction('eliminar')\">Eliminar</button>");
            out.println("        <button type=\"button\" class=\"button button-green\" onclick=\"setAction('agregar')\">Agregar</button>");
            out.println("        <button type=\"button\" class=\"button button-blue\" onclick=\"setAction('actualizar')\">Actualizar</button>");
            out.println("      </div>");
            out.println("    </form>");
            
            // JavaScript para manejar las acciones
            out.println("    <script>");
            out.println("      function setAction(action) {");
            out.println("        document.getElementById('formAction').value = action;");
            out.println("        if (action === 'eliminar' && !confirm('¿Está seguro que desea eliminar este estado?')) {");
            out.println("          return;");
            out.println("        }");
            out.println("        document.getElementById('estadoForm').submit();");
            out.println("      }");
            out.println("    </script>");
            out.println("  </div>");
            out.println("</body>");
            out.println("</html>");
        }
    }
}