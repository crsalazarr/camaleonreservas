package Controlador;

import com.mongodb.MongoClient;
import com.mongodb.client.MongoCollection;
import com.mongodb.client.MongoDatabase;
import org.bson.Document;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;
import java.io.PrintWriter;

@WebServlet(name = "GuardarImagenServlet", urlPatterns = {"/guardarImagen"})
public class GuardarImagenServlet extends HttpServlet {

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response) throws ServletException, IOException {
        // Mostrar el formulario HTML al usuario
        response.setContentType("text/html;charset=UTF-8");
        PrintWriter out = response.getWriter();

        out.println("<html>");
        out.println("<head>");
        out.println("<title>Probar Conexión MongoDB</title>");
        out.println("</head>");
        out.println("<body>");
        out.println("<h1>Guardar Imagen en MongoDB</h1>");
        out.println("<form action='guardarImagen' method='POST'>");
        out.println("<label for='imageName'>Nombre de la Imagen:</label>");
        out.println("<input type='text' id='imageName' name='imageName' required><br><br>");
        out.println("<label for='imagePath'>Ruta de la Imagen:</label>");
        out.println("<input type='text' id='imagePath' name='imagePath' required><br><br>");
        out.println("<input type='submit' value='Guardar Imagen'>");
        out.println("</form>");
        out.println("</body>");
        out.println("</html>");
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response) throws ServletException, IOException {
        // Obtén el nombre de la imagen y su ruta
        String imageName = request.getParameter("imageName");
        String imagePath = request.getParameter("imagePath");

        // Verifica si los parámetros son nulos
        if (imageName == null || imagePath == null) {
            response.getWriter().write("Faltan parámetros: imageName o imagePath");
            return;
        }

        // Conectar a MongoDB directamente desde el servlet
        MongoClient mongoClient = null;
        String resultMessage = "Error al conectar a MongoDB.";

        try {
            mongoClient = new MongoClient("localhost", 27017); // Cambia la URI si es necesario
            MongoDatabase database = mongoClient.getDatabase("imagenes"); // Cambia el nombre de la base de datos
            MongoCollection<Document> picturesCollection = database.getCollection("pitures"); // Cambia el nombre de la colección

            // Crea un documento para la imagen
            Document imageDocument = new Document("name", imageName)
                    .append("path", imagePath)
                    .append("timestamp", System.currentTimeMillis());

            // Insertar el documento en la colección
            picturesCollection.insertOne(imageDocument);
            resultMessage = "Imagen guardada correctamente en MongoDB.";
        } catch (Exception e) {
            resultMessage = "No se pudo conectar a MongoDB: " + e.getMessage();
        } finally {
            if (mongoClient != null) {
                mongoClient.close();
            }
        }

        // Responder al cliente
        PrintWriter out = response.getWriter();
        out.write("<html>");
        out.write("<head><title>Resultado</title></head>");
        out.write("<body>");
        out.write("<h2>" + resultMessage + "</h2>");
        out.write("<br><a href='guardarImagen'>Volver a intentarlo</a>");
        out.write("</body>");
        out.write("</html>");
    }
}
