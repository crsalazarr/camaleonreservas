package Controlador;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import java.io.IOException;
import java.io.PrintWriter;
import com.mongodb.MongoClient;
import com.mongodb.client.MongoCollection;
import com.mongodb.client.MongoDatabase;
import org.bson.Document;

@WebServlet(name = "EmpleadoServlet", urlPatterns = {"/Empleado"})
public class EmpleadoServlet extends HttpServlet {

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response) throws ServletException, IOException {
        HttpSession session = request.getSession();
        String nombreUsuario = (String) session.getAttribute("nombreUsuario");

        if (nombreUsuario == null) {
            response.sendRedirect("login");
            return;
        }

        // Obtener imagen de perfil desde MongoDB
        Integer cedulaUsuario = (Integer) session.getAttribute("cedulaUsuario");
        String imagenPerfilUrl = obtenerImagenPerfilDeMongoDB(cedulaUsuario);
        if (imagenPerfilUrl == null) {
            imagenPerfilUrl = "https://cdn-icons-png.flaticon.com/512/149/149071.png"; // Imagen por defecto
        }

        response.setContentType("text/html;charset=UTF-8");
        PrintWriter out = response.getWriter();

        out.println("<!DOCTYPE html>");
        out.println("<html lang='es' data-bs-theme='light'>");
        out.println("<head>");
        out.println("<meta charset='UTF-8'>");
        out.println("<meta name='viewport' content='width=device-width, initial-scale=1.0'>");
        out.println("<title>Panel Empleado | Camaleon Reserva</title>");
        
        // CDNs
        out.println("<link href='https://cdn.jsdelivr.net/npm/bootstrap@5.3.0/dist/css/bootstrap.min.css' rel='stylesheet'>");
        out.println("<link rel='stylesheet' href='https://cdn.jsdelivr.net/npm/bootstrap-icons@1.10.0/font/bootstrap-icons.css'>");
        out.println("<link href='https://fonts.googleapis.com/css2?family=Poppins:wght@300;400;500;600&display=swap' rel='stylesheet'>");
        
        // Estilos personalizados
        out.println("<style>");
        out.println(":root {");
        out.println("  --primary: #15b5b0;");
        out.println("  --primary-hover: #129a96;");
        out.println("  --primary-light: #e0f7f6;");
        out.println("  --secondary: #6c757d;");
        out.println("  --light: #f8f9fa;");
        out.println("  --dark: #212529;");
        out.println("  --border-radius: 12px;");
        out.println("  --box-shadow: 0 8px 24px rgba(0,0,0,0.08);");
        out.println("}");
        out.println("body {");
        out.println("  font-family: 'Poppins', sans-serif;");
        out.println("  background-color: #f5f7fa;");
        out.println("}");
        out.println(".navbar {");
        out.println("  padding: 1rem 0;");
        out.println("  box-shadow: 0 2px 10px rgba(0,0,0,0.05);");
        out.println("}");
        out.println(".navbar-brand {");
        out.println("  font-weight: 600;");
        out.println("  font-size: 1.25rem;");
        out.println("}");
        out.println(".employee-container {");
        out.println("  background: white;");
        out.println("  border-radius: var(--border-radius);");
        out.println("  box-shadow: var(--box-shadow);");
        out.println("  padding: 2rem;");
        out.println("  margin-top: 2rem;");
        out.println("  max-width: 800px;");
        out.println("}");
        out.println(".profile-image {");
        out.println("  width: 150px;");
        out.println("  height: 150px;");
        out.println("  margin: -75px auto 1.5rem;");
        out.println("  border: 4px solid white;");
        out.println("  border-radius: 50%;");
        out.println("  box-shadow: var(--box-shadow);");
        out.println("  overflow: hidden;");
        out.println("  position: relative;");
        out.println("  z-index: 1;");
        out.println("}");
        out.println(".profile-image img {");
        out.println("  width: 100%;");
        out.println("  height: 100%;");
        out.println("  object-fit: cover;");
        out.println("}");
        out.println(".employee-name {");
        out.println("  font-size: 1.5rem;");
        out.println("  font-weight: 600;");
        out.println("  margin-bottom: 2rem;");
        out.println("  color: var(--dark);");
        out.println("}");
        out.println(".btn-employee {");
        out.println("  background-color: var(--primary);");
        out.println("  border: none;");
        out.println("  border-radius: var(--border-radius);");
        out.println("  padding: 1rem;");
        out.println("  font-weight: 500;");
        out.println("  transition: all 0.3s ease;");
        out.println("  height: 100%;");
        out.println("  display: flex;");
        out.println("  flex-direction: column;");
        out.println("  align-items: center;");
        out.println("  justify-content: center;");
        out.println("}");
        out.println(".btn-employee:hover {");
        out.println("  background-color: var(--primary-hover);");
        out.println("  transform: translateY(-3px);");
        out.println("}");
        out.println(".btn-employee i {");
        out.println("  font-size: 2rem;");
        out.println("  margin-bottom: 0.5rem;");
        out.println("}");
        out.println(".hero-section {");
        out.println("  background: linear-gradient(135deg, rgba(21,181,176,0.9) 0%, rgba(16,158,153,0.9) 100%);");
        out.println("  color: white;");
        out.println("  padding: 3rem 0 6rem;");
        out.println("  margin-bottom: -3rem;");
        out.println("  border-radius: 0 0 var(--border-radius) var(--border-radius);");
        out.println("}");
        out.println("@media (max-width: 768px) {");
        out.println("  .btn-employee {");
        out.println("    margin-bottom: 1rem;");
        out.println("  }");
        out.println("}");
        out.println("</style>");
        out.println("</head>");
        
        out.println("<body>");
        
        // Barra de navegación
        out.println("<nav class='navbar navbar-expand-lg navbar-light bg-white'>");
        out.println("<div class='container'>");
        out.println("<a class='navbar-brand fw-bold' href='catalogo' style='color: var(--primary)'>");
        out.println("<i class='bi bi-box-seam me-2'></i>Camaleon Reserva");
        out.println("</a>");
        out.println("<div class='d-flex align-items-center'>");
        out.println("<a href='notificaciones' class='mx-2 text-secondary'><i class='bi bi-bell fs-5'></i></a>");
        out.println("<a href='perfil' class='mx-2'><img src='"+imagenPerfilUrl+"' class='rounded-circle' width='40' height='40' onerror=\"this.src='https://cdn-icons-png.flaticon.com/512/149/149071.png'\"></a>");
        out.println("</div>");
        out.println("</div>");
        out.println("</nav>");
        
        // Sección hero
        out.println("<section class='hero-section'>");
        out.println("<div class='container text-center'>");
        out.println("<h1 class='mb-3'>Panel de Empleado</h1>");
        out.println("<p class='lead'>Gestión integral de reservas y mobiliario</p>");
        out.println("</div>");
        out.println("</section>");
        
        // Contenido principal
        out.println("<div class='container'>");
        out.println("<div class='employee-container mx-auto'>");
        
        // Foto de perfil
        out.println("<div class='profile-image'>");
        out.println("<a href='perfil'>");
        out.println("<img src='"+imagenPerfilUrl+"' alt='Perfil' onerror=\"this.src='https://cdn-icons-png.flaticon.com/512/149/149071.png'\">");
        out.println("</a>");
        out.println("</div>");
        
        // Nombre del empleado
        out.println("<h2 class='employee-name text-center'>"+nombreUsuario+"</h2>");
        
        // Botones de acción
        out.println("<div class='row g-4'>");
        
        // Reserva para cliente
        out.println("<div class='col-md-4'>");
        out.println("<a href='reservar-cliente' class='btn btn-employee text-white text-decoration-none'>");
        out.println("<i class='bi bi-calendar-plus'></i>");
        out.println("<span>Reserva para Cliente</span>");
        out.println("</a>");
        out.println("</div>");
        
        // Gestión de mobiliario
        out.println("<div class='col-md-4'>");
        out.println("<a href='editarmobiliario' class='btn btn-employee text-white text-decoration-none'>");
        out.println("<i class='bi bi-box-seam'></i>");
        out.println("<span>Gestión de Mobiliario</span>");
        out.println("</a>");
        out.println("</div>");
        
        // Recepción de mobiliario
        out.println("<div class='col-md-4'>");
        out.println("<a href='recepcion-mobiliario' class='btn btn-employee text-white text-decoration-none'>");
        out.println("<i class='bi bi-box-arrow-in-down'></i>");
        out.println("<span>Recepción de Mobiliario</span>");
        out.println("</a>");
        out.println("</div>");
        
        out.println("</div>"); // Cierre row
        
        out.println("</div>"); // Cierre employee-container
        out.println("</div>"); // Cierre container
        
        // Scripts
        out.println("<script src='https://cdn.jsdelivr.net/npm/bootstrap@5.3.0/dist/js/bootstrap.bundle.min.js'></script>");
        out.println("</body>");
        out.println("</html>");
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