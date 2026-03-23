package Controlador;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.MultipartConfig;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.io.PrintWriter;
import java.util.List;
import logica.Mobiliario;
import interfaces.IMobiliario;

@WebServlet(name = "EditarArticuloServlet", urlPatterns = {"/Editararticulo"})
@MultipartConfig
public class EditarArticuloServlet extends HttpServlet {

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {

        response.setContentType("text/html;charset=UTF-8");
        PrintWriter out = response.getWriter();

        // Obtener el ID del mobiliario a editar
        String idStr = request.getParameter("id");
        int idMobiliario = 0;

        try {
            if (idStr != null && !idStr.isEmpty()) {
                idMobiliario = Integer.parseInt(idStr);
            }

            // Obtener los datos del mobiliario
            IMobiliario eMobiliario = new Mobiliario();
            List<Mobiliario> listaMobiliario = eMobiliario.obtenerTodosLosMobiliarios();
            Mobiliario mobiliario = null;

            // Buscar el mobiliario específico por ID
            for (Mobiliario m : listaMobiliario) {
                if (m.pkidMobiliario == idMobiliario) {
                    mobiliario = m;
                    break;
                }
            }

            // Si no se encuentra el mobiliario, redirigir a una página de error o lista
            if (mobiliario == null && idMobiliario > 0) {
                response.sendRedirect("ListaMobiliario");
                return;
            }

            // Valores por defecto (para cuando se crea un nuevo mobiliario)
            String nombre = "";
            int precio = 0;
            int cantidad = 0;
            String descripcion = "";
            String estado = "disponible";
            String color = "";
            String imagenUrl = "";

            // Si estamos editando, usar los valores existentes
            if (mobiliario != null) {
                nombre = mobiliario.nombreMobiliario;
                precio = mobiliario.precioMobiliario;
                cantidad = mobiliario.cantidadMobiliario;
                descripcion = mobiliario.descripcionMobiliario;
                estado = mobiliario.estadoMobiliario != null ? mobiliario.estadoMobiliario : "disponible";
                color = mobiliario.colorMobiliario != null ? mobiliario.colorMobiliario : "";
                imagenUrl = "mostrar-imagen?id=" + mobiliario.pkidMobiliario;
            }

            // Generar HTML del formulario
            out.println("<!DOCTYPE html>");
            out.println("<html lang='es' data-bs-theme='light'>");
            out.println("<head>");
            out.println("<meta charset='UTF-8'>");
            out.println("<meta name='viewport' content='width=device-width, initial-scale=1.0'>");
            out.println("<title>" + (idMobiliario > 0 ? "Editar" : "Agregar") + " Artículo | Camaleon Reserva</title>");
            
            // CDNs consistentes con CatalogoServlet
            out.println("<link href='https://cdn.jsdelivr.net/npm/bootstrap@5.3.0/dist/css/bootstrap.min.css' rel='stylesheet'>");
            out.println("<link rel='stylesheet' href='https://cdn.jsdelivr.net/npm/bootstrap-icons@1.10.0/font/bootstrap-icons.css'>");
            out.println("<link href='https://fonts.googleapis.com/css2?family=Poppins:wght@300;400;500;600&display=swap' rel='stylesheet'>");
            
            // Estilos personalizados consistentes
            out.println("<style>");
            out.println(":root {");
            out.println("  --primary: #15b5b0;");
            out.println("  --primary-hover: #129a96;");
            out.println("  --primary-light: #e0f7f6;");
            out.println("  --light: #f8f9fa;");
            out.println("  --dark: #212529;");
            out.println("  --border-radius: 12px;");
            out.println("  --box-shadow: 0 8px 24px rgba(0,0,0,0.08);");
            out.println("}");
            out.println("body {");
            out.println("  font-family: 'Poppins', sans-serif;");
            out.println("  background-color: #f5f7fa;");
            out.println("  color: var(--dark);");
            out.println("}");
            out.println(".admin-container {");
            out.println("  max-width: 800px;");
            out.println("  margin: 2rem auto;");
            out.println("}");
            out.println(".admin-card {");
            out.println("  border: none;");
            out.println("  border-radius: var(--border-radius);");
            out.println("  box-shadow: var(--box-shadow);");
            out.println("}");
            out.println(".admin-header {");
            out.println("  background: var(--primary);");
            out.println("  color: white;");
            out.println("  border-radius: var(--border-radius) var(--border-radius) 0 0 !important;");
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
            out.println(".preview-image {");
            out.println("  width: 100%;");
            out.println("  height: 200px;");
            out.println("  object-fit: cover;");
            out.println("  border-radius: var(--border-radius);");
            out.println("  margin-bottom: 1rem;");
            out.println("  cursor: pointer;");
            out.println("  transition: transform 0.3s ease;");
            out.println("}");
            out.println(".preview-image:hover {");
            out.println("  transform: scale(1.02);");
            out.println("}");
            out.println(".file-upload {");
            out.println("  position: relative;");
            out.println("  overflow: hidden;");
            out.println("  display: inline-block;");
            out.println("  width: 100%;");
            out.println("}");
            out.println(".file-upload-btn {");
            out.println("  width: 100%;");
            out.println("  padding: 0.75rem 1.5rem;");
            out.println("  border-radius: 8px;");
            out.println("  background-color: var(--primary-light);");
            out.println("  color: var(--primary);");
            out.println("  border: 1px dashed var(--primary);");
            out.println("  text-align: center;");
            out.println("  cursor: pointer;");
            out.println("  transition: all 0.3s ease;");
            out.println("}");
            out.println(".file-upload-btn:hover {");
            out.println("  background-color: rgba(21,181,176,0.1);");
            out.println("}");
            out.println(".file-upload-input {");
            out.println("  position: absolute;");
            out.println("  left: 0;");
            out.println("  top: 0;");
            out.println("  opacity: 0;");
            out.println("  width: 100%;");
            out.println("  height: 100%;");
            out.println("  cursor: pointer;");
            out.println("}");
            out.println("</style>");
            out.println("</head>");
            
            out.println("<body>");
            
            // Barra de navegación consistente
            out.println("<nav class='navbar navbar-expand-lg navbar-light bg-white mb-4'>");
            out.println("<div class='container'>");
            out.println("<a class='navbar-brand fw-bold' href='catalogo' style='color: var(--primary)'>");
            out.println("<i class='bi bi-box-seam me-2'></i>Camaleon Reserva");
            out.println("</a>");
            out.println("<div class='d-flex align-items-center'>");
            out.println("<a href='ListaMobiliario' class='btn btn-outline-primary btn-sm me-2'>Volver</a>");
            out.println("</div>");
            out.println("</div>");
            out.println("</nav>");
            
            // Contenedor principal
            out.println("<div class='container admin-container'>");
            out.println("<div class='card admin-card'>");
            
            // Encabezado
            out.println("<div class='card-header admin-header py-3'>");
            out.println("<h5 class='card-title mb-0 fw-medium'><i class='bi bi-pencil-square me-2'></i>" + 
                       (idMobiliario > 0 ? "EDITAR ARTÍCULO" : "AGREGAR NUEVO ARTÍCULO") + "</h5>");
            out.println("</div>");
            
            // Cuerpo del formulario
            out.println("<div class='card-body p-4'>");
            
            // Mensaje de estado si existe
            String mensaje = request.getParameter("mensaje");
            String tipoMensaje = request.getParameter("tipo");
            if (mensaje != null && !mensaje.isEmpty()) {
                String alertClass = "success".equals(tipoMensaje) ? "alert-success" : "alert-danger";
                out.println("<div class='alert " + alertClass + " alert-dismissible fade show' role='alert'>");
                out.println(mensaje);
                out.println("<button type='button' class='btn-close' data-bs-dismiss='alert' aria-label='Close'></button>");
                out.println("</div>");
            }

            // Formulario con método POST y multipart para manejar archivos
            out.println("<form action='Editararticulo' method='post' enctype='multipart/form-data'>");

            // Campo oculto para el ID si estamos editando
            if (idMobiliario > 0) {
                out.println("<input type='hidden' name='idMobiliario' value='" + idMobiliario + "'>");
            }

            // Sección de imagen
            out.println("<div class='mb-4 text-center'>");
            if (idMobiliario > 0 && mobiliario != null) {
                out.println("<img src='" + imagenUrl + "' class='preview-image' id='imagePreview' " +
                            "onclick='document.getElementById(\"imagenes\").click()'>");
            } else {
                out.println("<div class='preview-image bg-light d-flex align-items-center justify-content-center' " +
                            "id='imagePreview' onclick='document.getElementById(\"imagenes\").click()'>");
                out.println("<div class='text-center text-muted'>");
                out.println("<i class='bi bi-image fs-1'></i>");
                out.println("<p class='mb-0'>Haz clic para subir una imagen</p>");
                out.println("</div>");
                out.println("</div>");
            }
            
            out.println("<div class='file-upload'>");
            out.println("<label class='file-upload-btn'>");
            out.println("<i class='bi bi-cloud-arrow-up me-1'></i> Seleccionar imágenes");
            out.println("<input type='file' name='imagenes' id='imagenes' class='file-upload-input' " +
                       "multiple accept='image/*' onchange='previewImage(this)'>");
            out.println("</label>");
            out.println("</div>");
            out.println("<small class='text-muted'>Formatos aceptados: JPG, PNG. Máx. 5MB por imagen.</small>");
            out.println("</div>");

            // Campos del formulario
            out.println("<div class='row g-3'>");
            
            // Nombre
            out.println("<div class='col-md-12'>");
            out.println("<label for='nombre' class='form-label'>Nombre del Artículo</label>");
            out.println("<input type='text' class='form-control' id='nombre' name='nombre' value='" + 
                         nombre + "' required>");
            out.println("</div>");
            
            // Precio y Cantidad
            out.println("<div class='col-md-6'>");
            out.println("<label for='precio' class='form-label'>Precio por día</label>");
            out.println("<div class='input-group'>");
            out.println("<span class='input-group-text'>$</span>");
            out.println("<input type='number' class='form-control' id='precio' name='precio' value='" + 
                       precio + "' min='0' required>");
            out.println("</div>");
            out.println("</div>");
            
            out.println("<div class='col-md-6'>");
            out.println("<label for='cantidad' class='form-label'>Cantidad disponible</label>");
            out.println("<input type='number' class='form-control' id='cantidad' name='cantidad' value='" + 
                       cantidad + "' min='0' required>");
            out.println("</div>");
            
            // Color
            out.println("<div class='col-md-6'>");
            out.println("<label for='color' class='form-label'>Color</label>");
            out.println("<input type='text' class='form-control' id='color' name='color' value='" + 
                       color + "' placeholder='Ej: Blanco, Negro, Madera'>");
            out.println("</div>");
            
            // Estado
            out.println("<div class='col-md-6'>");
            out.println("<label for='estado' class='form-label'>Estado</label>");
            out.println("<select class='form-select' id='estado' name='estado'>");
            out.println("<option value='disponible' " + ("disponible".equalsIgnoreCase(estado) ? "selected" : "") + ">Disponible</option>");
            out.println("<option value='en mantenimiento' " + ("en mantenimiento".equalsIgnoreCase(estado) ? "selected" : "") + ">En Mantenimiento</option>");
            out.println("<option value='reservado' " + ("reservado".equalsIgnoreCase(estado) ? "selected" : "") + ">Reservado</option>");
            out.println("<option value='fuera de servicio' " + ("fuera de servicio".equalsIgnoreCase(estado) ? "selected" : "") + ">Fuera de Servicio</option>");
            out.println("</select>");
            out.println("</div>");
            
            // Descripción
            out.println("<div class='col-12'>");
            out.println("<label for='descripcion' class='form-label'>Descripción</label>");
            out.println("<textarea class='form-control' id='descripcion' name='descripcion' rows='3' required>" + 
                       descripcion + "</textarea>");
            out.println("</div>");
            
            // Botones de acción
            out.println("<div class='col-12 mt-4'>");
            out.println("<div class='d-flex justify-content-between'>");
            out.println("<a href='ListaMobiliario' class='btn btn-outline-secondary'>Cancelar</a>");
            out.println("<button type='submit' class='btn btn-primary'>");
            out.println("<i class='bi bi-save me-1'></i> " + (idMobiliario > 0 ? "Actualizar" : "Guardar"));
            out.println("</button>");
            out.println("</div>");
            out.println("</div>");
            
            out.println("</div>"); // Cierre del row
            out.println("</form>");
            out.println("</div>"); // Cierre del card-body
            out.println("</div>"); // Cierre del card
            out.println("</div>"); // Cierre del container
            
            // Scripts
            out.println("<script src='https://cdn.jsdelivr.net/npm/bootstrap@5.3.0/dist/js/bootstrap.bundle.min.js'></script>");
            out.println("<script>");
            out.println("function previewImage(input) {");
            out.println("  const preview = document.getElementById('imagePreview');");
            out.println("  if (input.files && input.files[0]) {");
            out.println("    const reader = new FileReader();");
            out.println("    reader.onload = function(e) {");
            out.println("      if (preview.classList.contains('bg-light')) {");
            out.println("        preview.classList.remove('bg-light');");
            out.println("        preview.innerHTML = '';");
            out.println("        preview.style.backgroundImage = 'none';");
            out.println("      }");
            out.println("      preview.src = e.target.result;");
            out.println("      preview.style.objectFit = 'cover';");
            out.println("    };");
            out.println("    reader.readAsDataURL(input.files[0]);");
            out.println("  }");
            out.println("}");
            out.println("</script>");
            
            out.println("</body>");
            out.println("</html>");

        } catch (Exception e) {
            out.println("Error al cargar el formulario: " + e.getMessage());
            e.printStackTrace();
        } finally {
            out.close();
        }
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {

        request.setCharacterEncoding("UTF-8");

        try {
            // Recuperar parámetros del formulario
            String idStr = request.getParameter("idMobiliario");
            String nombre = request.getParameter("nombre");
            String precioStr = request.getParameter("precio");
            String cantidadStr = request.getParameter("cantidad");
            String descripcion = request.getParameter("descripcion");
            String estado = request.getParameter("estado");
            String color = request.getParameter("color");

            // Validar y convertir datos
            int idMobiliario = 0;
            if (idStr != null && !idStr.isEmpty()) {
                idMobiliario = Integer.parseInt(idStr);
            }

            int precio = 0;
            try {
                precio = Integer.parseInt(precioStr);
            } catch (NumberFormatException e) {
                response.sendRedirect("Editararticulo?id=" + idMobiliario + 
                                    "&mensaje=El precio debe ser un número&tipo=error");
                return;
            }

            int cantidad = 0;
            try {
                cantidad = Integer.parseInt(cantidadStr);
            } catch (NumberFormatException e) {
                response.sendRedirect("Editararticulo?id=" + idMobiliario + 
                                    "&mensaje=La cantidad debe ser un número&tipo=error");
                return;
            }

            // Validar campos requeridos
            if (nombre == null || nombre.trim().isEmpty() || 
                descripcion == null || descripcion.trim().isEmpty()) {
                response.sendRedirect("Editararticulo?id=" + idMobiliario + 
                                    "&mensaje=Todos los campos son obligatorios&tipo=error");
                return;
            }

            // Crear instancia de EMobiliario
            IMobiliario eMobiliario = new Mobiliario();
            String resultado;

            // Si estamos editando un mobiliario existente
            if (idMobiliario > 0) {
                resultado = eMobiliario.actualizarMobiliario(
                    idMobiliario, nombre, precio, cantidad, descripcion, estado);

                if ("OK".equals(resultado)) {
                    response.sendRedirect("Editararticulo?id=" + idMobiliario + 
                                       "&mensaje=Mobiliario actualizado correctamente&tipo=success");
                } else {
                    response.sendRedirect("Editararticulo?id=" + idMobiliario + 
                                       "&mensaje=" + resultado + "&tipo=error");
                }
            } else {
                // Si estamos agregando un nuevo mobiliario
                // Asumimos categoría 1 como predeterminada
                int categoriaId = 1; 

                resultado = eMobiliario.insertarMobiliario(nombre, cantidad, descripcion, categoriaId, precio);

                if ("OK".equals(resultado)) {
                    response.sendRedirect("Editararticulo?mensaje=Mobiliario agregado correctamente&tipo=success");
                } else {
                    response.sendRedirect("Editararticulo?mensaje=" + resultado + "&tipo=error");
                }
            }

        } catch (Exception e) {
            response.sendRedirect("Editararticulo?mensaje=Error en el procesamiento: " + 
                                e.getMessage() + "&tipo=error");
            e.printStackTrace();
        }
    }
}