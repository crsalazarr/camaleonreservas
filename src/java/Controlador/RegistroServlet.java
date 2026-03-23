package Controlador;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.io.PrintWriter;
import java.util.regex.Pattern;
import interfaces.IUsuario;
import logica.Usuario;

@WebServlet("/RegistroServlet")
public class RegistroServlet extends HttpServlet {
    
    // Patrones de validación
    private static final Pattern EMAIL_PATTERN = 
        Pattern.compile("^[A-Za-z0-9+_.-]+@(.+)$");
    private static final Pattern PHONE_PATTERN = 
        Pattern.compile("^[0-9]{7,15}$");
    private static final Pattern NAME_PATTERN = 
        Pattern.compile("^[a-zA-ZÀ-ÿ\\s]{2,100}$");
    
    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        
        // Configurar encoding para caracteres especiales
        request.setCharacterEncoding("UTF-8");
        response.setCharacterEncoding("UTF-8");
        response.setContentType("text/html; charset=UTF-8");
        
        PrintWriter out = response.getWriter();
        
        try {
            // Recoger datos del formulario
            String nombre = request.getParameter("nombreusuario");
            String telefono = request.getParameter("telefonousuario");
            String direccion = request.getParameter("direccionusuario");
            String cedulaStr = request.getParameter("cedulausuario");
            String correo = request.getParameter("correousuario");
            String contrasena = request.getParameter("contraseniausuario");
            
            // Validación de campos vacíos
            if (esVacioONulo(nombre) || esVacioONulo(telefono) || esVacioONulo(direccion) ||
                esVacioONulo(cedulaStr) || esVacioONulo(correo) || esVacioONulo(contrasena)) {
                
                mostrarError(out, "Error: Todos los campos son obligatorios", "Registro.html");
                return;
            }
            
            // Limpiar espacios
            nombre = nombre.trim();
            telefono = telefono.trim();
            direccion = direccion.trim();
            cedulaStr = cedulaStr.trim();
            correo = correo.trim().toLowerCase();
            contrasena = contrasena.trim();
            
            // Validaciones específicas
            if (!NAME_PATTERN.matcher(nombre).matches()) {
                mostrarError(out, "Error: El nombre solo debe contener letras y espacios (2-100 caracteres)", "Registro.html");
                return;
            }
            
            if (!PHONE_PATTERN.matcher(telefono).matches()) {
                mostrarError(out, "Error: El teléfono debe contener solo números (7-15 dígitos)", "Registro.html");
                return;
            }
            
            if (direccion.length() < 5 || direccion.length() > 200) {
                mostrarError(out, "Error: La dirección debe tener entre 5 y 200 caracteres", "Registro.html");
                return;
            }
            
            if (!EMAIL_PATTERN.matcher(correo).matches()) {
                mostrarError(out, "Error: El formato del correo electrónico no es válido", "Registro.html");
                return;
            }
            
            if (contrasena.length() < 6 || contrasena.length() > 50) {
                mostrarError(out, "Error: La contraseña debe tener entre 6 y 50 caracteres", "Registro.html");
                return;
            }
            
            // Convertir y validar cédula
            long cedula;
            try {
                cedula = Long.parseLong(cedulaStr);
                if (cedula <= 0) {
                    mostrarError(out, "Error: La cédula debe ser un número positivo", "Registro.html");
                    return;
                }
            } catch (NumberFormatException e) {
                mostrarError(out, "Error: La cédula debe ser un número válido", "Registro.html");
                return;
            }
            
            // Insertar en la base de datos
            IUsuario eUsuario = new Usuario();
            String mensaje = eUsuario.insertarUsuario(nombre, correo, telefono, direccion, contrasena, (int)cedula);
            
            if ("OK".equals(mensaje)) {
                mostrarExito(out);
            } else {
                mostrarError(out, "Error al registrar usuario: " + mensaje, "Registro.html");
            }
            
        } catch (Exception e) {
            e.printStackTrace(); // Para debugging
            mostrarError(out, "Error del sistema: " + e.getMessage(), "Registro.html");
        } finally {
            if (out != null) {
                out.close();
            }
        }
    }
    
    /**
     * Verifica si un string es nulo o vacío
     */
    private boolean esVacioONulo(String str) {
        return str == null || str.trim().isEmpty();
    }
    
    /**
     * Muestra una página de error
     */
    private void mostrarError(PrintWriter out, String mensaje, String urlRetorno) {
        out.println("<!DOCTYPE html>");
        out.println("<html lang='es'>");
        out.println("<head>");
        out.println("<meta charset='UTF-8'>");
        out.println("<meta name='viewport' content='width=device-width, initial-scale=1.0'>");
        out.println("<title>Error - Camaleon Reserva</title>");
        out.println("<style>");
        out.println("body { font-family: 'Segoe UI', sans-serif; background: #f5f5f5; margin: 0; padding: 20px; }");
        out.println(".container { max-width: 600px; margin: 50px auto; background: white; padding: 40px; border-radius: 10px; box-shadow: 0 5px 15px rgba(0,0,0,0.1); text-align: center; }");
        out.println(".error-icon { color: #e74c3c; font-size: 50px; margin-bottom: 20px; }");
        out.println("h1 { color: #e74c3c; margin-bottom: 20px; }");
        out.println("p { color: #666; margin-bottom: 30px; line-height: 1.6; }");
        out.println(".btn { display: inline-block; background: #15b5b0; color: white; padding: 12px 24px; text-decoration: none; border-radius: 6px; transition: background 0.3s; }");
        out.println(".btn:hover { background: #109e99; }");
        out.println("</style>");
        out.println("</head>");
        out.println("<body>");
        out.println("<div class='container'>");
        out.println("<div class='error-icon'>⚠️</div>");
        out.println("<h1>¡Oops! Algo salió mal</h1>");
        out.println("<p>" + mensaje + "</p>");
        out.println("<a href='" + urlRetorno + "' class='btn'>Volver al formulario</a>");
        out.println("</div>");
        out.println("</body>");
        out.println("</html>");
    }
    
    /**
     * Muestra una página de éxito
     */
    private void mostrarExito(PrintWriter out) {
        out.println("<!DOCTYPE html>");
        out.println("<html lang='es'>");
        out.println("<head>");
        out.println("<meta charset='UTF-8'>");
        out.println("<meta name='viewport' content='width=device-width, initial-scale=1.0'>");
        out.println("<title>Registro Exitoso - Camaleon Reserva</title>");
        out.println("<style>");
        out.println("body { font-family: 'Segoe UI', sans-serif; background: #f5f5f5; margin: 0; padding: 20px; }");
        out.println(".container { max-width: 600px; margin: 50px auto; background: white; padding: 40px; border-radius: 10px; box-shadow: 0 5px 15px rgba(0,0,0,0.1); text-align: center; }");
        out.println(".success-icon { color: #27ae60; font-size: 50px; margin-bottom: 20px; }");
        out.println("h1 { color: #27ae60; margin-bottom: 20px; }");
        out.println("p { color: #666; margin-bottom: 20px; line-height: 1.6; }");
        out.println(".loading { margin: 20px 0; }");
        out.println(".spinner { display: inline-block; width: 20px; height: 20px; border: 3px solid #f3f3f3; border-top: 3px solid #15b5b0; border-radius: 50%; animation: spin 1s linear infinite; }");
        out.println("@keyframes spin { 0% { transform: rotate(0deg); } 100% { transform: rotate(360deg); } }");
        out.println(".btn { display: inline-block; background: #15b5b0; color: white; padding: 12px 24px; text-decoration: none; border-radius: 6px; transition: background 0.3s; }");
        out.println(".btn:hover { background: #109e99; }");
        out.println("</style>");
        out.println("</head>");
        out.println("<body>");
        out.println("<div class='container'>");
        out.println("<div class='success-icon'>✅</div>");
        out.println("<h1>¡Registro exitoso!</h1>");
        out.println("<p>Tu cuenta ha sido creada correctamente. Serás redirigido al inicio de sesión en unos segundos.</p>");
        out.println("<div class='loading'>");
        out.println("<div class='spinner'></div>");
        out.println("<p>Redirigiendo...</p>");
        out.println("</div>");
        out.println("<p>Si no eres redirigido automáticamente, <a href='Login.html' class='btn'>haz clic aquí</a>.</p>");
        out.println("<script>setTimeout(function() { window.location.href = 'Login.html'; }, 3000);</script>");
        out.println("</div>");
        out.println("</body>");
        out.println("</html>");
    }
}