package Controlador;

import com.mongodb.MongoClient;
import com.mongodb.client.MongoCollection;
import com.mongodb.client.MongoDatabase;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.bson.Document;

import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;

@WebServlet("/imagen-perfil")
public class ImagenPerfilServlet extends HttpServlet {
    
    private static final String UPLOAD_DIRECTORY = System.getProperty("user.home") + "/uploads/perfiles";
    
    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        
        String cedulaParam = request.getParameter("cedula");
        String fileName = request.getParameter("file");
        
        if (cedulaParam == null || fileName == null) {
            response.sendRedirect("https://cdn-icons-png.flaticon.com/512/149/149071.png");
            return;
        }
        
        try {
            int cedula = Integer.parseInt(cedulaParam);
            
            // Verificar que el archivo pertenece al usuario en MongoDB
            if (!verificarArchivoEnMongoDB(cedula, fileName)) {
                response.sendRedirect("https://cdn-icons-png.flaticon.com/512/149/149071.png");
                return;
            }
            
            // Construir la ruta del archivo
            Path filePath = Paths.get(UPLOAD_DIRECTORY, fileName);
            File file = filePath.toFile();
            
            if (!file.exists() || !file.isFile()) {
                response.sendRedirect("https://cdn-icons-png.flaticon.com/512/149/149071.png");
                return;
            }
            
            // Determinar el tipo de contenido
            String contentType = Files.probeContentType(filePath);
            if (contentType == null || !contentType.startsWith("image/")) {
                contentType = "image/jpeg";
            }
            
            // Configurar la respuesta
            response.setContentType(contentType);
            response.setContentLength((int) file.length());
            
            // Configurar headers para cache
            response.setHeader("Cache-Control", "public, max-age=31536000");
            response.setDateHeader("Expires", System.currentTimeMillis() + 31536000000L);
            
            // Enviar el archivo
            try (FileInputStream fis = new FileInputStream(file);
                 OutputStream os = response.getOutputStream()) {
                
                byte[] buffer = new byte[8192];
                int bytesRead;
                while ((bytesRead = fis.read(buffer)) != -1) {
                    os.write(buffer, 0, bytesRead);
                }
                os.flush();
            }
            
        } catch (Exception e) {
            response.sendRedirect("https://cdn-icons-png.flaticon.com/512/149/149071.png");
        }
    }
    
    private boolean verificarArchivoEnMongoDB(int cedulaUsuario, String fileName) {
        MongoClient mongoClient = null;
        try {
            mongoClient = new MongoClient("localhost", 27017);
            MongoDatabase database = mongoClient.getDatabase("imagenes");
            MongoCollection<Document> userImages = database.getCollection("user_profiles");
            
            Document query = new Document("user_id", cedulaUsuario)
                    .append("file_name", fileName);
            
            Document result = userImages.find(query).first();
            return result != null;
            
        } catch (Exception e) {
            return false;
        } finally {
            if (mongoClient != null) {
                mongoClient.close();
            }
        }
    }
}