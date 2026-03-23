package Controlador;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import interfaces.IMobiliario;
import logica.Mobiliario;

@WebServlet("/mostrar-imagen")
public class MostrarImagenServlet extends HttpServlet {
    
    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        
        // Obtener el ID del mobiliario desde los parámetros
        String idMobiliarioStr = request.getParameter("id");
        if (idMobiliarioStr == null || idMobiliarioStr.isEmpty()) {
            response.sendError(HttpServletResponse.SC_BAD_REQUEST, "ID de mobiliario no especificado");
            return;
        }
        
        try {
            int idMobiliario = Integer.parseInt(idMobiliarioStr);
            
            // Obtener la ruta de la imagen desde MongoDB
            IMobiliario eMobiliario = new Mobiliario();
            String rutaImagen = eMobiliario.obtenerRutaImagen(idMobiliario);
            
            if (rutaImagen == null) {
                // Si no se encuentra la imagen, mostrar una imagen por defecto
                response.sendRedirect("https://via.placeholder.com/80");
                return;
            }
            
            // Verificar que el archivo existe
            Path archivoPath = Paths.get(rutaImagen);
            if (!Files.exists(archivoPath)) {
                response.sendRedirect("https://via.placeholder.com/80");
                return;
            }
            
            // Determinar el tipo de contenido basado en la extensión del archivo
            String tipoContenido = getServletContext().getMimeType(rutaImagen);
            if (tipoContenido == null) {
                tipoContenido = "application/octet-stream";
            }
            
            // Establecer cabeceras de respuesta
            response.setContentType(tipoContenido);
            response.setContentLength((int) Files.size(archivoPath));
            
            // Enviar la imagen al cliente
            try (InputStream in = Files.newInputStream(archivoPath);
                 OutputStream out = response.getOutputStream()) {
                
                byte[] buffer = new byte[4096];
                int bytesRead;
                
                while ((bytesRead = in.read(buffer)) != -1) {
                    out.write(buffer, 0, bytesRead);
                }
            }
            
        } catch (NumberFormatException e) {
            response.sendError(HttpServletResponse.SC_BAD_REQUEST, "ID de mobiliario inválido");
        } catch (Exception e) {
            e.printStackTrace();
            response.sendError(HttpServletResponse.SC_INTERNAL_SERVER_ERROR, "Error al obtener la imagen");
        }
    }
}