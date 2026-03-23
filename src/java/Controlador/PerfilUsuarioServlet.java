package Controlador;

import com.mongodb.MongoClient;
import com.mongodb.client.MongoCollection;
import com.mongodb.client.MongoDatabase;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.MultipartConfig;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.*;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.io.PrintWriter;
import java.io.UnsupportedEncodingException;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.UUID;
import logica.Usuario;
import org.bson.Document;
import interfaces.IUsuario;

@WebServlet("/perfil")
@MultipartConfig(fileSizeThreshold = 1024 * 1024 * 1, // 1 MB
        maxFileSize = 1024 * 1024 * 10,      // 10 MB
        maxRequestSize = 1024 * 1024 * 100)   // 100 MB
public class PerfilUsuarioServlet extends HttpServlet {

    private static final String UPLOAD_DIRECTORY = System.getProperty("user.home") + "/uploads/perfiles";
    
    @Override
    public void init() throws ServletException {
        super.init();
        File uploadDir = new File(UPLOAD_DIRECTORY);
        if (!uploadDir.exists()) {
            boolean created = uploadDir.mkdirs();
            System.out.println("Directorio de uploads creado: " + created + " en: " + UPLOAD_DIRECTORY);
        }
    }

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        request.setCharacterEncoding("UTF-8");
        response.setCharacterEncoding("UTF-8");

        HttpSession session = request.getSession(false);
        if (session == null || session.getAttribute("cedulaUsuario") == null) {
            response.sendRedirect("login");
            return;
        }

        if ("true".equals(request.getParameter("logout"))) {
            session.invalidate();
            response.sendRedirect("login");
            return;
        }

        if ("inactivar".equals(request.getParameter("accion"))) {
            int cedula = (int) session.getAttribute("cedulaUsuario");
            IUsuario dao = new Usuario();
            boolean inactivado = dao.eliminarUsuario(cedula);
            if (inactivado) {
                session.invalidate();
                response.sendRedirect("login?mensaje=Cuenta inactivada exitosamente");
                return;
            } else {
                response.sendRedirect("perfil?mensaje=" + encodeURLParam("Error al inactivar la cuenta"));
                return;
            }
        }

        int cedula = (int) session.getAttribute("cedulaUsuario");
        IUsuario dao = new Usuario();
        Usuario usuario = dao.obtenerUsuarioPorCedula(cedula);

        if (usuario == null) {
            response.sendRedirect("login");
            return;
        }

        String imagenPerfilUrl = obtenerImagenPerfilDeMongoDB(cedula);
        if (imagenPerfilUrl == null) {
            imagenPerfilUrl = "https://cdn-icons-png.flaticon.com/512/149/149071.png";
        }

        String mensaje = request.getParameter("mensaje") != null ? request.getParameter("mensaje") : "";
        mostrarPerfil(response, usuario, mensaje, imagenPerfilUrl);
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        request.setCharacterEncoding("UTF-8");
        response.setCharacterEncoding("UTF-8");

        HttpSession session = request.getSession(false);
        if (session == null || session.getAttribute("cedulaUsuario") == null) {
            response.sendRedirect("login");
            return;
        }

        int cedula = (int) session.getAttribute("cedulaUsuario");
        IUsuario dao = new Usuario();
        Usuario usuario = dao.obtenerUsuarioPorCedula(cedula);

        if (usuario == null) {
            response.sendRedirect("login");
            return;
        }

        String accion = request.getParameter("accion");
        String mensaje = "";

        if ("actualizar".equals(accion)) {
            usuario.nombreusuario = request.getParameter("nombre");
            usuario.direccionusuario = request.getParameter("direccion");
            usuario.telefonousuario = request.getParameter("telefono");
            usuario.correousuario = request.getParameter("correo");

            boolean actualizado = dao.actualizarUsuario(usuario);
            mensaje = actualizado ? "Datos actualizados correctamente." : "No se pudo actualizar.";

        } else if ("cambiar".equals(accion)) {
            String nueva = request.getParameter("nueva");
            String confirmar = request.getParameter("confirmar");

            if (nueva != null && nueva.equals(confirmar)) {
                usuario.contraseñausuario = nueva;
                boolean cambiado = dao.actualizarUsuario(usuario);
                mensaje = cambiado ? "Contraseña actualizada." : "Error al cambiar contraseña.";
            } else {
                mensaje = "Las contraseñas no coinciden.";
            }
        } else if ("cambiar-imagen".equals(accion)) {
            Part filePart = request.getPart("imagenPerfil");
            if (filePart != null && filePart.getSize() > 0) {
                mensaje = guardarImagenPerfil(filePart, cedula);
            } else {
                mensaje = "No se seleccionó ninguna imagen.";
            }
        }

        response.sendRedirect("perfil?mensaje=" + encodeURLParam(mensaje));
    }

    private String encodeURLParam(String param) {
        try {
            return URLEncoder.encode(param, StandardCharsets.UTF_8.toString());
        } catch (UnsupportedEncodingException e) {
            return param;
        }
    }

    private String guardarImagenPerfil(Part filePart, int cedulaUsuario) {
        try {
            String contentType = filePart.getContentType();
            if (contentType == null || !contentType.startsWith("image/")) {
                return "El archivo debe ser una imagen";
            }

            String fileName = getSubmittedFileName(filePart);
            if (fileName == null || fileName.isEmpty()) {
                fileName = "imagen.jpg";
            }
            
            String fileExtension = "";
            int lastDot = fileName.lastIndexOf(".");
            if (lastDot > 0) {
                fileExtension = fileName.substring(lastDot);
            } else {
                fileExtension = ".jpg";
            }
            
            String uniqueFileName = "user-" + cedulaUsuario + "-" + System.currentTimeMillis() + fileExtension;
            Path filePath = Paths.get(UPLOAD_DIRECTORY, uniqueFileName);
            Files.createDirectories(filePath.getParent());
            
            try (InputStream input = filePart.getInputStream()) {
                Files.copy(input, filePath, StandardCopyOption.REPLACE_EXISTING);
            }
            
            guardarImagenEnMongoDB(cedulaUsuario, uniqueFileName, filePath.toString());
            
            return "Imagen de perfil actualizada correctamente.";
        } catch (Exception e) {
            e.printStackTrace();
            return "Error al guardar la imagen: " + e.getMessage();
        }
    }

    private void guardarImagenEnMongoDB(int cedulaUsuario, String fileName, String filePath) {
        MongoClient mongoClient = null;
        try {
            mongoClient = new MongoClient("localhost", 27017);
            MongoDatabase database = mongoClient.getDatabase("imagenes");
            MongoCollection<Document> userImages = database.getCollection("user_profiles");
            
            userImages.deleteMany(new Document("user_id", cedulaUsuario));
            
            Document imageDoc = new Document("user_id", cedulaUsuario)
                    .append("file_name", fileName)
                    .append("file_path", filePath)
                    .append("upload_date", System.currentTimeMillis());
            
            userImages.insertOne(imageDoc);
        } catch (Exception e) {
            e.printStackTrace();
        } finally {
            if (mongoClient != null) {
                mongoClient.close();
            }
        }
    }

    private String obtenerImagenPerfilDeMongoDB(int cedulaUsuario) {
        MongoClient mongoClient = null;
        try {
            mongoClient = new MongoClient("localhost", 27017);
            MongoDatabase database = mongoClient.getDatabase("imagenes");
            MongoCollection<Document> userImages = database.getCollection("user_profiles");
            
            Document imageDoc = userImages.find(new Document("user_id", cedulaUsuario)).first();
            if (imageDoc != null) {
                String filePath = imageDoc.getString("file_path");
                File imageFile = new File(filePath);
                if (imageFile.exists()) {
                    return "imagen-perfil?cedula=" + cedulaUsuario + "&file=" + imageDoc.getString("file_name");
                }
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

    private void mostrarPerfil(HttpServletResponse response, Usuario usuario, String mensaje, String imagenPerfilUrl) throws IOException {
        response.setContentType("text/html;charset=UTF-8");
        PrintWriter out = response.getWriter();

        out.println("<!DOCTYPE html>");
        out.println("<html lang='es' data-bs-theme='light'>");
        out.println("<head>");
        out.println("  <meta charset='UTF-8'>");
        out.println("  <meta name='viewport' content='width=device-width, initial-scale=1.0'>");
        out.println("  <title>Perfil de Usuario | Camaleon Reserva</title>");
        
        // CDNs para diseño moderno
        out.println("  <link href='https://cdn.jsdelivr.net/npm/bootstrap@5.3.0/dist/css/bootstrap.min.css' rel='stylesheet'>");
        out.println("  <link rel='stylesheet' href='https://cdn.jsdelivr.net/npm/bootstrap-icons@1.10.0/font/bootstrap-icons.css'>");
        out.println("  <link href='https://fonts.googleapis.com/css2?family=Poppins:wght@300;400;500;600;700&display=swap' rel='stylesheet'>");
        out.println("  <link rel='stylesheet' href='https://cdnjs.cloudflare.com/ajax/libs/animate.css/4.1.1/animate.min.css'/>");
        
        // Estilos personalizados
        out.println("  <style>");
        out.println("    :root {");
        out.println("      --primary: #15b5b0;");
        out.println("      --primary-hover: #129a96;");
        out.println("      --primary-light: #e0f7f6;");
        out.println("      --secondary: #6c757d;");
        out.println("      --light: #f8f9fa;");
        out.println("      --dark: #212529;");
        out.println("      --border-radius: 12px;");
        out.println("      --box-shadow: 0 8px 24px rgba(0,0,0,0.08);");
        out.println("    }");
        out.println("    body {");
        out.println("      font-family: 'Poppins', sans-serif;");
        out.println("      background-color: #f5f7fa;");
        out.println("      color: var(--dark);");
        out.println("    }");
        out.println("    .profile-container {");
        out.println("      background: white;");
        out.println("      border-radius: var(--border-radius);");
        out.println("      box-shadow: var(--box-shadow);");
        out.println("      padding: 2.5rem;");
        out.println("      margin: 2rem auto;");
        out.println("      max-width: 1000px;");
        out.println("    }");
        out.println("    .profile-header {");
        out.println("      border-bottom: 1px solid #eee;");
        out.println("      padding-bottom: 1.5rem;");
        out.println("      margin-bottom: 2rem;");
        out.println("    }");
        out.println("    .profile-title {");
        out.println("      font-weight: 700;");
        out.println("      color: var(--dark);");
        out.println("      margin-bottom: 0.5rem;");
        out.println("    }");
        out.println("    .profile-subtitle {");
        out.println("      color: var(--secondary);");
        out.println("      font-weight: 400;");
        out.println("    }");
        out.println("    .profile-section {");
        out.println("      margin-bottom: 2.5rem;");
        out.println("    }");
        out.println("    .section-title {");
        out.println("      font-weight: 600;");
        out.println("      color: var(--dark);");
        out.println("      margin-bottom: 1.5rem;");
        out.println("      position: relative;");
        out.println("      padding-bottom: 0.5rem;");
        out.println("    }");
        out.println("    .section-title:after {");
        out.println("      content: '';");
        out.println("      position: absolute;");
        out.println("      left: 0;");
        out.println("      bottom: 0;");
        out.println("      width: 50px;");
        out.println("      height: 3px;");
        out.println("      background: var(--primary);");
        out.println("      border-radius: 3px;");
        out.println("    }");
        out.println("    .form-label {");
        out.println("      font-weight: 500;");
        out.println("      margin-bottom: 0.5rem;");
        out.println("      color: #495057;");
        out.println("    }");
        out.println("    .form-control, .form-select {");
        out.println("      border-radius: 8px;");
        out.println("      padding: 0.75rem 1rem;");
        out.println("      border: 1px solid #e0e0e0;");
        out.println("    }");
        out.println("    .form-control:focus, .form-select:focus {");
        out.println("      border-color: var(--primary);");
        out.println("      box-shadow: 0 0 0 0.25rem rgba(21, 181, 176, 0.25);");
        out.println("    }");
        out.println("    .btn-primary {");
        out.println("      background-color: var(--primary);");
        out.println("      border-color: var(--primary);");
        out.println("      font-weight: 500;");
        out.println("      padding: 0.75rem 1.5rem;");
        out.println("      border-radius: 8px;");
        out.println("      transition: all 0.3s ease;");
        out.println("    }");
        out.println("    .btn-primary:hover {");
        out.println("      background-color: var(--primary-hover);");
        out.println("      border-color: var(--primary-hover);");
        out.println("      transform: translateY(-2px);");
        out.println("    }");
        out.println("    .btn-outline-danger {");
        out.println("      border-radius: 8px;");
        out.println("      font-weight: 500;");
        out.println("      padding: 0.75rem 1.5rem;");
        out.println("    }");
        out.println("    .profile-picture-container {");
        out.println("      text-align: center;");
        out.println("      margin-bottom: 1.5rem;");
        out.println("    }");
        out.println("    .profile-picture {");
        out.println("      width: 150px;");
        out.println("      height: 150px;");
        out.println("      object-fit: cover;");
        out.println("      border-radius: 50%;");
        out.println("      border: 5px solid white;");
        out.println("      box-shadow: var(--box-shadow);");
        out.println("      transition: all 0.3s ease;");
        out.println("    }");
        out.println("    .profile-picture:hover {");
        out.println("      transform: scale(1.05);");
        out.println("    }");
        out.println("    .profile-actions {");
        out.println("      display: flex;");
        out.println("      gap: 1rem;");
        out.println("      justify-content: center;");
        out.println("      margin-top: 1rem;");
        out.println("    }");
        out.println("    .profile-actions .btn {");
        out.println("      min-width: 120px;");
        out.println("    }");
        out.println("    .alert-success {");
        out.println("      background-color: #e8f5e9;");
        out.println("      border-color: #c8e6c9;");
        out.println("      color: #2e7d32;");
        out.println("      border-radius: 8px;");
        out.println("    }");
        out.println("    .alert-danger {");
        out.println("      border-radius: 8px;");
        out.println("    }");
        out.println("    .file-upload-label {");
        out.println("      cursor: pointer;");
        out.println("      display: inline-block;");
        out.println("      padding: 0.5rem 1rem;");
        out.println("      background-color: var(--primary-light);");
        out.println("      color: var(--primary);");
        out.println("      border-radius: 8px;");
        out.println("      transition: all 0.3s ease;");
        out.println("      font-weight: 500;");
        out.println("      font-size: 0.875rem;");
        out.println("    }");
        out.println("    .file-upload-label:hover {");
        out.println("      background-color: var(--primary);");
        out.println("      color: white;");
        out.println("    }");
        out.println("    .file-upload-input {");
        out.println("      display: none;");
        out.println("    }");
        out.println("    .nav-tabs .nav-link.active {");
        out.println("      color: var(--primary);");
        out.println("      font-weight: 500;");
        out.println("      border-bottom: 3px solid var(--primary);");
        out.println("    }");
        out.println("    .nav-tabs .nav-link {");
        out.println("      color: var(--secondary);");
        out.println("      font-weight: 500;");
        out.println("      border: none;");
        out.println("      padding: 0.75rem 1.5rem;");
        out.println("    }");
        out.println("    .nav-tabs .nav-link:hover {");
        out.println("      color: var(--primary);");
        out.println("    }");
        out.println("  </style>");
        out.println("</head>");
        
        out.println("<body>");
        out.println("<div class='container py-5'>");
        out.println("  <div class='profile-container animate__animated animate__fadeIn'>");
        
        // Encabezado
        out.println("    <div class='profile-header'>");
        out.println("      <h1 class='profile-title'>Mi Perfil</h1>");
        out.println("      <p class='profile-subtitle'>Administra tu información personal y configuración de cuenta</p>");
        out.println("    </div>");
        
        // Mensajes de estado
        if (!mensaje.isEmpty()) {
            out.println("    <div class='alert alert-success alert-dismissible fade show' role='alert'>");
            out.println("      <i class='bi bi-check-circle-fill me-2'></i>" + mensaje);
            out.println("      <button type='button' class='btn-close' data-bs-dismiss='alert' aria-label='Close'></button>");
            out.println("    </div>");
        }
        
        out.println("    <div class='row'>");
        out.println("      <div class='col-lg-4 mb-4 mb-lg-0'>");
        
        // Panel lateral con foto de perfil
        out.println("        <div class='card border-0 shadow-sm'>");
        out.println("          <div class='card-body text-center p-4'>");
        out.println("            <div class='profile-picture-container'>");
        out.println("              <img src='" + imagenPerfilUrl + "' alt='Foto de perfil' class='profile-picture' id='imagePreview' onerror=\"this.src='https://cdn-icons-png.flaticon.com/512/149/149071.png'\">");
        out.println("            </div>");
        out.println("            <h5 class='mb-1'>" + (usuario.nombreusuario != null ? usuario.nombreusuario : "Usuario") + "</h5>");
        out.println("            <p class='text-muted small mb-3'>" + (usuario.correousuario != null ? usuario.correousuario : "Sin correo") + "</p>");
        
        // Formulario para cambiar imagen
        out.println("            <form id='formImagen' method='POST' action='perfil' enctype='multipart/form-data'>");
        out.println("              <input type='hidden' name='accion' value='cambiar-imagen'>");
        out.println("              <label for='imagenPerfil' class='file-upload-label mb-3'>");
        out.println("                <i class='bi bi-camera-fill me-2'></i>Cambiar foto");
        out.println("              </label>");
        out.println("              <input type='file' id='imagenPerfil' name='imagenPerfil' accept='image/*' class='file-upload-input'>");
        out.println("            </form>");
        
        out.println("            <div class='profile-actions'>");
        out.println("              <a href='perfil?logout=true' class='btn btn-outline-danger btn-sm'>");
        out.println("                <i class='bi bi-box-arrow-right me-1'></i>Salir");
        out.println("              </a>");
        out.println("              <a href='perfil?accion=inactivar' class='btn btn-outline-secondary btn-sm' onclick=\"return confirm('¿Estás seguro de que deseas inactivar tu cuenta? Esta acción no se puede deshacer.');\">");
        out.println("                <i class='bi bi-person-x-fill me-1'></i>Inactivar");
        out.println("              </a>");
        out.println("            </div>");
        out.println("          </div>");
        out.println("        </div>");
        out.println("      </div>");
        
        // Contenido principal
        out.println("      <div class='col-lg-8'>");
        out.println("        <ul class='nav nav-tabs mb-4' id='profileTabs' role='tablist'>");
        out.println("          <li class='nav-item' role='presentation'>");
        out.println("            <button class='nav-link active' id='info-tab' data-bs-toggle='tab' data-bs-target='#info' type='button' role='tab' aria-controls='info' aria-selected='true'>");
        out.println("              <i class='bi bi-person-fill me-1'></i>Información");
        out.println("            </button>");
        out.println("          </li>");
        out.println("          <li class='nav-item' role='presentation'>");
        out.println("            <button class='nav-link' id='password-tab' data-bs-toggle='tab' data-bs-target='#password' type='button' role='tab' aria-controls='password' aria-selected='false'>");
        out.println("              <i class='bi bi-lock-fill me-1'></i>Contraseña");
        out.println("            </button>");
        out.println("          </li>");
        out.println("        </ul>");
        
        out.println("        <div class='tab-content' id='profileTabsContent'>");
        
        // Pestaña de información personal
        out.println("          <div class='tab-pane fade show active' id='info' role='tabpanel' aria-labelledby='info-tab'>");
        out.println("            <div class='card border-0 shadow-sm'>");
        out.println("              <div class='card-body p-4'>");
        out.println("                <h5 class='section-title mb-4'><i class='bi bi-person-lines-fill me-2'></i>Información Personal</h5>");
        
        out.println("                <form method='POST' action='perfil'>");
        out.println("                  <input type='hidden' name='cedula' value='" + usuario.cedulausuario + "'>");
        out.println("                  <input type='hidden' name='accion' value='actualizar'>");
        
        out.println("                  <div class='row mb-3'>");
        out.println("                    <div class='col-md-6 mb-3 mb-md-0'>");
        out.println("                      <label for='nombre' class='form-label'>Nombre completo</label>");
        out.println("                      <input type='text' class='form-control' id='nombre' name='nombre' value='" + (usuario.nombreusuario != null ? usuario.nombreusuario : "") + "'>");
        out.println("                    </div>");
        out.println("                    <div class='col-md-6'>");
        out.println("                      <label for='telefono' class='form-label'>Teléfono</label>");
        out.println("                      <input type='text' class='form-control' id='telefono' name='telefono' value='" + (usuario.telefonousuario != null ? usuario.telefonousuario : "") + "'>");
        out.println("                    </div>");
        out.println("                  </div>");
        
        out.println("                  <div class='mb-3'>");
        out.println("                    <label for='correo' class='form-label'>Correo electrónico</label>");
        out.println("                    <input type='email' class='form-control' id='correo' name='correo' value='" + (usuario.correousuario != null ? usuario.correousuario : "") + "'>");
        out.println("                  </div>");
        
        out.println("                  <div class='mb-4'>");
        out.println("                    <label for='direccion' class='form-label'>Dirección</label>");
        out.println("                    <input type='text' class='form-control' id='direccion' name='direccion' value='" + (usuario.direccionusuario != null ? usuario.direccionusuario : "") + "'>");
        out.println("                  </div>");
        
        out.println("                  <div class='d-grid'>");
        out.println("                    <button type='submit' class='btn btn-primary'>");
        out.println("                      <i class='bi bi-save-fill me-1'></i>Guardar cambios");
        out.println("                    </button>");
        out.println("                  </div>");
        out.println("                </form>");
        out.println("              </div>");
        out.println("            </div>");
        out.println("          </div>");
        
        // Pestaña de cambio de contraseña
        out.println("          <div class='tab-pane fade' id='password' role='tabpanel' aria-labelledby='password-tab'>");
        out.println("            <div class='card border-0 shadow-sm'>");
        out.println("              <div class='card-body p-4'>");
        out.println("                <h5 class='section-title mb-4'><i class='bi bi-shield-lock-fill me-2'></i>Cambiar Contraseña</h5>");
        
        out.println("                <form method='POST' action='perfil'>");
        out.println("                  <input type='hidden' name='cedula' value='" + usuario.cedulausuario + "'>");
        out.println("                  <input type='hidden' name='accion' value='cambiar'>");
        
        out.println("                  <div class='mb-3'>");
        out.println("                    <label for='actual' class='form-label'>Contraseña actual</label>");
        out.println("                    <input type='password' class='form-control' id='actual' name='contrasenaActual' placeholder='Ingresa tu contraseña actual'>");
        out.println("                  </div>");
        
        out.println("                  <div class='mb-3'>");
        out.println("                    <label for='nueva' class='form-label'>Nueva contraseña</label>");
        out.println("                    <input type='password' class='form-control' id='nueva' name='nueva' placeholder='Ingresa tu nueva contraseña'>");
        out.println("                  </div>");
        
        out.println("                  <div class='mb-4'>");
        out.println("                    <label for='confirmar' class='form-label'>Confirmar nueva contraseña</label>");
        out.println("                    <input type='password' class='form-control' id='confirmar' name='confirmar' placeholder='Confirma tu nueva contraseña'>");
        out.println("                  </div>");
        
        out.println("                  <div class='d-grid'>");
        out.println("                    <button type='submit' class='btn btn-primary'>");
        out.println("                      <i class='bi bi-key-fill me-1'></i>Cambiar contraseña");
        out.println("                    </button>");
        out.println("                  </div>");
        out.println("                </form>");
        out.println("              </div>");
        out.println("            </div>");
        out.println("          </div>");
        out.println("        </div>");
        out.println("      </div>");
        out.println("    </div>");
        out.println("  </div>");
        out.println("</div>");
        
        // Scripts
        out.println("<script src='https://cdn.jsdelivr.net/npm/bootstrap@5.3.0/dist/js/bootstrap.bundle.min.js'></script>");
        out.println("<script>");
        out.println("document.getElementById('imagenPerfil').addEventListener('change', function(event) {");
        out.println("  const file = event.target.files[0];");
        out.println("  if(file) {");
        out.println("    if (!file.type.startsWith('image/')) {");
        out.println("      alert('Por favor selecciona un archivo de imagen válido (JPEG, PNG, etc.)');");
        out.println("      return;");
        out.println("    }");
        out.println("    ");
        out.println("    // Mostrar vista previa");
        out.println("    const reader = new FileReader();");
        out.println("    const preview = document.getElementById('imagePreview');");
        out.println("    reader.onload = function(e) {");
        out.println("      preview.src = e.target.result;");
        out.println("      preview.classList.add('animate__animated', 'animate__pulse');");
        out.println("      setTimeout(() => {");
        out.println("        preview.classList.remove('animate__animated', 'animate__pulse');");
        out.println("      }, 1000);");
        out.println("    };");
        out.println("    reader.readAsDataURL(file);");
        out.println("    ");
        out.println("    // Enviar formulario automáticamente");
        out.println("    document.getElementById('formImagen').submit();");
        out.println("  }");
        out.println("});");
        out.println("</script>");
        
        out.println("</body>");
        out.println("</html>");
    }

    private String getSubmittedFileName(Part part) {
        String contentDisposition = part.getHeader("content-disposition");
        if (contentDisposition == null) return null;
        
        String[] items = contentDisposition.split(";");
        
        for (String item : items) {
            if (item.trim().startsWith("filename")) {
                String fileName = item.substring(item.indexOf('=') + 1).trim();
                if (fileName.startsWith("\"") && fileName.endsWith("\"")) {
                    fileName = fileName.substring(1, fileName.length() - 1);
                }
                return fileName;
            }
        }
        return null;
    }
}