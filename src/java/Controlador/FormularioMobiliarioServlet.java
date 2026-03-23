package Controlador;

import com.mongodb.MongoClient;
import com.mongodb.client.MongoCollection;
import com.mongodb.client.MongoDatabase;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.MultipartConfig;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.Part;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.io.PrintWriter;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.List;
import java.util.UUID;
import logica.Categoria;
import logica.Mobiliario;
import org.bson.Document;
import interfaces.ICategoria;
import interfaces.IMobiliario;

@WebServlet("/formulariomobiliario")
@MultipartConfig
public class FormularioMobiliarioServlet extends HttpServlet {
    
    private static final String UPLOAD_DIRECTORY = "uploads";

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {

        response.setContentType("text/html; charset=UTF-8");

        ICategoria eCategoria = new Categoria();
        List<Categoria> categorias = eCategoria.obtenerTodasLasCategorias();

        PrintWriter out = response.getWriter();
        out.println("<!DOCTYPE html>");
        out.println("<html lang='es' data-bs-theme='light'>");
        out.println("<head>");
        out.println("<meta charset='UTF-8'>");
        out.println("<meta name='viewport' content='width=device-width, initial-scale=1.0'>");
        out.println("<title>Agregar Mobiliario | Camaleon Reserva</title>");
        
        // CDNs consistentes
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
        out.println(".form-container {");
        out.println("  max-width: 800px;");
        out.println("  margin: 2rem auto;");
        out.println("  padding: 2rem;");
        out.println("  background: white;");
        out.println("  border-radius: var(--border-radius);");
        out.println("  box-shadow: var(--box-shadow);");
        out.println("}");
        out.println(".form-header {");
        out.println("  margin-bottom: 2rem;");
        out.println("  padding-bottom: 1rem;");
        out.println("  border-bottom: 1px solid #eee;");
        out.println("}");
        out.println(".form-title {");
        out.println("  font-weight: 600;");
        out.println("  color: var(--primary);");
        out.println("}");
        out.println(".form-label {");
        out.println("  font-weight: 500;");
        out.println("  margin-bottom: 0.5rem;");
        out.println("}");
        out.println(".form-control, .form-select {");
        out.println("  border-radius: 8px;");
        out.println("  padding: 0.75rem 1rem;");
        out.println("}");
        out.println(".form-control:focus, .form-select:focus {");
        out.println("  border-color: var(--primary);");
        out.println("  box-shadow: 0 0 0 0.25rem rgba(21,181,176,0.25);");
        out.println("}");
        out.println(".btn-primary {");
        out.println("  background-color: var(--primary);");
        out.println("  border-color: var(--primary);");
        out.println("  font-weight: 500;");
        out.println("  padding: 0.75rem 1.5rem;");
        out.println("  border-radius: 8px;");
        out.println("}");
        out.println(".btn-primary:hover {");
        out.println("  background-color: var(--primary-hover);");
        out.println("  border-color: var(--primary-hover);");
        out.println("}");
        out.println(".image-upload-container {");
        out.println("  margin: 1.5rem 0;");
        out.println("}");
        out.println(".image-preview {");
        out.println("  max-width: 100%;");
        out.println("  max-height: 300px;");
        out.println("  border-radius: var(--border-radius);");
        out.println("  box-shadow: var(--box-shadow);");
        out.println("  margin-top: 1rem;");
        out.println("  display: none;");
        out.println("}");
        out.println(".file-upload-label {");
        out.println("  display: block;");
        out.println("  padding: 1.5rem;");
        out.println("  border: 2px dashed #ddd;");
        out.println("  border-radius: var(--border-radius);");
        out.println("  text-align: center;");
        out.println("  cursor: pointer;");
        out.println("  transition: all 0.3s ease;");
        out.println("}");
        out.println(".file-upload-label:hover {");
        out.println("  border-color: var(--primary);");
        out.println("  background-color: var(--primary-light);");
        out.println("}");
        out.println(".file-upload-input {");
        out.println("  display: none;");
        out.println("}");
        out.println(".color-option {");
        out.println("  display: inline-block;");
        out.println("  width: 20px;");
        out.println("  height: 20px;");
        out.println("  margin-right: 8px;");
        out.println("  vertical-align: middle;");
        out.println("  border-radius: 50%;");
        out.println("  border: 1px solid #ddd;");
        out.println("}");
        out.println("</style>");
        out.println("</head>");
        
        out.println("<body>");
        out.println("<div class='container py-4'>");
        out.println("<div class='form-container'>");
        
        // Header con título
        out.println("<div class='form-header'>");
        out.println("<h1 class='form-title'><i class='bi bi-box-seam me-2'></i>Agregar Mobiliario</h1>");
        out.println("</div>");
        
        // Mensajes de éxito o error
        String mensaje = request.getParameter("mensaje");
        String tipo = request.getParameter("tipo");
        if (mensaje != null && !mensaje.isEmpty()) {
            out.println("<div class='alert alert-" + (tipo != null ? tipo : "info") + " alert-dismissible fade show'>");
            out.println(mensaje);
            out.println("<button type='button' class='btn-close' data-bs-dismiss='alert' aria-label='Close'></button>");
            out.println("</div>");
        }
        
        out.println("<form action='formulariomobiliario' method='POST' enctype='multipart/form-data'>");
        out.println("<div class='row g-3'>");
        
        // Nombre del artículo
        out.println("<div class='col-md-12'>");
        out.println("<label for='nombremobiliario' class='form-label'>Nombre del artículo</label>");
        out.println("<input type='text' class='form-control' id='nombremobiliario' name='nombremobiliario' required>");
        out.println("</div>");
        
        // Precio y Cantidad
        out.println("<div class='col-md-6'>");
        out.println("<label for='preciomobiliario' class='form-label'>Precio por día</label>");
        out.println("<div class='input-group'>");
        out.println("<span class='input-group-text'>$</span>");
        out.println("<input type='number' class='form-control' id='preciomobiliario' name='preciomobiliario' step='0.01' min='0' required>");
        out.println("</div>");
        out.println("</div>");
        
        out.println("<div class='col-md-6'>");
        out.println("<label for='cantidadmobiliario' class='form-label'>Cantidad disponible</label>");
        out.println("<input type='number' class='form-control' id='cantidadmobiliario' name='cantidadmobiliario' min='1' required>");
        out.println("</div>");
        
        // Color
        out.println("<div class='col-md-6'>");
        out.println("<label for='colormobiliario' class='form-label'>Color</label>");
        out.println("<select class='form-select' id='colormobiliario' name='colormobiliario'>");
        out.println("<option value=''>Seleccione un color</option>");
        
        // Grupos de colores optimizados
        String[] colorGroups = {
            "Colores Básicos:#FF0000,Rojo:#0000FF,Azul:#00FF00,Verde:#FFFF00,Amarillo:#000000,Negro:#FFFFFF,Blanco:#808080,Gris:#C0C0C0,Plateado:#FFD700,Dorado",
            "Colores Pastel:#FFD1DC,Rosa Pastel:#A7C7E7,Azul Pastel:#C1E1C1,Verde Pastel:#E6E6FA,Lavanda:#FFDAB9,Melocotón:#98FF98,Menta:#F5F5DC,Beige",
            "Colores Vibrantes:#FF00FF,Fucsia:#40E0D0,Turquesa:#FF5F1F,Naranja Neón:#00FF00,Verde Lima:#FFFF33,Amarillo Neón:#FF00AA,Magenta",
            "Colores Naturales:#964B00,Marrón:#F0E68C,Caqui:#808000,Oliva:#E2725B,Terracota:#228B22,Verde Bosque:#000080,Azul Marino:#708090,Gris Pizarra",
            "Colores Metálicos:#CD7F32,Bronce:#B87333,Cobre:#E0BFB8,Oro Rosa:#E5E4E2,Platino:#B4B4B4,Acero",
            "Colores Modernos:#005F6A,Azul Petróleo:#50C878,Verde Esmeralda:#722F37,Vino:#383838,Grafito:#483C32,Taupe:#00A86B,Verde Jade"
        };
        
        for (String group : colorGroups) {
            String[] parts = group.split(":");
            out.println("<optgroup label='" + parts[0] + "'>");
            for (int i = 1; i < parts.length; i++) {
                String[] color = parts[i].split(",");
                out.println("<option value='" + color[1] + "' data-color='" + color[0] + "'>");
                out.println("<span class='color-option' style='background-color:" + color[0] + "'></span> " + color[1]);
                out.println("</option>");
            }
            out.println("</optgroup>");
        }
        
        out.println("</select>");
        out.println("</div>");
        
        // Categoría
        out.println("<div class='col-md-6'>");
        out.println("<label for='fkidcategoria' class='form-label'>Categoría</label>");
        out.println("<select class='form-select' id='fkidcategoria' name='fkidcategoria' required>");
        out.println("<option value=''>Seleccione una categoría</option>");
        for (Categoria cat : categorias) {
            out.printf("<option value='%d' title='%s'>%s</option>%n",
                    cat.pkidCategoria,
                    cat.descripcionCategoria != null ? cat.descripcionCategoria : "",
                    cat.nombreCategoria);
        }
        out.println("</select>");
        out.println("</div>");
        
        // Descripción
        out.println("<div class='col-12'>");
        out.println("<label for='descripcionmobiliario' class='form-label'>Descripción</label>");
        out.println("<textarea class='form-control' id='descripcionmobiliario' name='descripcionmobiliario' rows='4' required></textarea>");
        out.println("</div>");
        
        // Imagen
        out.println("<div class='col-12'>");
        out.println("<div class='image-upload-container'>");
        out.println("<label class='form-label'>Imagen del artículo</label>");
        out.println("<label for='imagen' class='file-upload-label'>");
        out.println("<i class='bi bi-cloud-arrow-up me-2'></i>");
        out.println("<span id='file-name'>Seleccionar imagen</span>");
        out.println("<input type='file' id='imagen' name='imagen' class='file-upload-input' accept='image/*'>");
        out.println("</label>");
        out.println("<img id='imagePreview' class='image-preview'>");
        out.println("</div>");
        out.println("</div>");
        
        // Botón de enviar
        out.println("<div class='col-12 mt-4'>");
        out.println("<button type='submit' class='btn btn-primary w-100 py-3'>");
        out.println("<i class='bi bi-save me-2'></i>Guardar Mobiliario</button>");
        out.println("</div>");
        
        out.println("</div>"); // row
        out.println("</form>");
        out.println("</div>"); // form-container
        out.println("</div>"); // container
        
        // Scripts
        out.println("<script src='https://cdn.jsdelivr.net/npm/bootstrap@5.3.0/dist/js/bootstrap.bundle.min.js'></script>");
        out.println("<script>");
        out.println("// Previsualización de imagen");
        out.println("document.getElementById('imagen').addEventListener('change', function(event) {");
        out.println("  const file = event.target.files[0];");
        out.println("  const fileNameElement = document.getElementById('file-name');");
        out.println("  const preview = document.getElementById('imagePreview');");
        out.println("  ");
        out.println("  if(file) {");
        out.println("    fileNameElement.textContent = file.name;");
        out.println("    const reader = new FileReader();");
        out.println("    reader.onload = function(e) {");
        out.println("      preview.src = e.target.result;");
        out.println("      preview.style.display = 'block';");
        out.println("    }");
        out.println("    reader.readAsDataURL(file);");
        out.println("  } else {");
        out.println("    fileNameElement.textContent = 'Seleccionar imagen';");
        out.println("    preview.style.display = 'none';");
        out.println("  }");
        out.println("});");
        out.println("</script>");
        
        out.println("</body>");
        out.println("</html>");
    }
    
    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response) 
            throws ServletException, IOException {
        
        try {
            // Recuperar parámetros del formulario
            String nombreMobiliario = request.getParameter("nombremobiliario");
            int cantidadMobiliario = Integer.parseInt(request.getParameter("cantidadmobiliario"));
            String descripcionMobiliario = request.getParameter("descripcionmobiliario");
            int fkidCategoria = Integer.parseInt(request.getParameter("fkidcategoria"));
            double precioMobiliario = Double.parseDouble(request.getParameter("preciomobiliario"));
            String colorMobiliario = request.getParameter("colormobiliario");
            
            // Procesar archivo de imagen
            Part filePart = request.getPart("imagen");
            String fileName = getSubmittedFileName(filePart);
            String fileExtension = getFileExtension(fileName);
            
            // Generar nombre único para evitar colisiones
            String uniqueFileName = UUID.randomUUID().toString() + fileExtension;
            
            // Crear el directorio de uploads si no existe
            String applicationPath = request.getServletContext().getRealPath("");
            String uploadPath = applicationPath + File.separator + UPLOAD_DIRECTORY;
            File uploadDir = new File(uploadPath);
            if (!uploadDir.exists()) {
                uploadDir.mkdirs();
            }
            
            // Guardar el archivo físicamente
            Path filePath = Paths.get(uploadPath, uniqueFileName);
            try (InputStream input = filePart.getInputStream()) {
                Files.copy(input, filePath, StandardCopyOption.REPLACE_EXISTING);
            }
            
            // Registrar el mobiliario en MySQL y la imagen en MongoDB
            IMobiliario eMobiliario = new Mobiliario();
            String resultado = eMobiliario.insertarMobiliarioConImagen(
                    nombreMobiliario, 
                    cantidadMobiliario, 
                    descripcionMobiliario, 
                    fkidCategoria, 
                    precioMobiliario,
                    uniqueFileName,
                    uploadPath + File.separator + uniqueFileName,
                    colorMobiliario);
            
            if (resultado.startsWith("OK")) {
                int mobiliarioId = Integer.parseInt(resultado.substring(3));
                response.sendRedirect("formulariomobiliario?mensaje=Artículo agregado correctamente (ID: " + mobiliarioId + ")&tipo=success");
            } else {
                response.sendRedirect("formulariomobiliario?mensaje=" + resultado + "&tipo=error");
            }
            
        } catch (Exception e) {
            e.printStackTrace();
            response.sendRedirect("formulariomobiliario?mensaje=Error: " + e.getMessage() + "&tipo=error");
        }
    }
    
    private String getSubmittedFileName(Part part) {
        String contentDisposition = part.getHeader("content-disposition");
        String[] items = contentDisposition.split(";");
        
        for (String item : items) {
            if (item.trim().startsWith("filename")) {
                return item.substring(item.indexOf('=') + 2, item.length() - 1);
            }
        }
        return "";
    }
    
    private String getFileExtension(String fileName) {
        int dotIndex = fileName.lastIndexOf('.');
        return (dotIndex == -1) ? "" : fileName.substring(dotIndex);
    }
}