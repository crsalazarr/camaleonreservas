package Controlador;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.*;
import java.io.IOException;
import java.io.PrintWriter;
import logica.Usuario;
import interfaces.IUsuario;

@WebServlet("/reservar-cliente")
public class ReservaEmpleadoServlet extends HttpServlet {

    private IUsuario eUsuario;

    @Override
    public void init() throws ServletException {
        eUsuario = new Usuario();
    }

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        HttpSession session = request.getSession(false);
        if (session == null || !"Empleado".equalsIgnoreCase((String) session.getAttribute("rolUsuario"))) {
            response.sendRedirect("login");
            return;
        }
        mostrarFormulario(response, "", "", "", "", "", "", false);
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        String action = request.getParameter("action");
        
        if ("buscar".equals(action)) {
            buscarCliente(request, response);
        } else if ("reservar".equals(action)) {
            procesarReserva(request, response);
        }
    }

    private void buscarCliente(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        String cedulaStr = request.getParameter("cedulaBusqueda");
        String mensaje = "";
        boolean clienteEncontrado = false;
        
        try {
            if (cedulaStr == null || cedulaStr.trim().isEmpty()) {
                mensaje = "Por favor ingrese un número de cédula";
                mostrarFormulario(response, "", "", "", "", "", mensaje, false);
                return;
            }
            
            int cedula = Integer.parseInt(cedulaStr.trim());
            Usuario usuario = eUsuario.obtenerUsuarioPorCedula(cedula);
            
            if (usuario != null) {
                clienteEncontrado = true;
                mensaje = "Cliente encontrado. Puede continuar con la reserva o modificar los datos si es necesario.";
                mostrarFormulario(response, 
                    String.valueOf(usuario.cedulausuario),
                    usuario.nombreusuario != null ? usuario.nombreusuario : "",
                    usuario.telefonousuario != null ? usuario.telefonousuario : "",
                    usuario.direccionusuario != null ? usuario.direccionusuario : "",
                    usuario.correousuario != null ? usuario.correousuario : "",
                    mensaje, 
                    clienteEncontrado);
            } else {
                mensaje = "Cliente no registrado. Complete los datos para continuar con el registro.";
                mostrarFormulario(response, cedulaStr, "", "", "", "", mensaje, false);
            }
        } catch (NumberFormatException e) {
            mensaje = "La cédula debe ser un número válido";
            mostrarFormulario(response, cedulaStr, "", "", "", "", mensaje, false);
        } catch (Exception e) {
            mensaje = "Error al buscar cliente: " + e.getMessage();
            mostrarFormulario(response, cedulaStr, "", "", "", "", mensaje, false);
        }
    }

    private void procesarReserva(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        String cedulaStr = request.getParameter("cedula");
        String nombre = request.getParameter("nombre");
        String telefono = request.getParameter("telefono");
        String direccion = request.getParameter("direccion");
        String correo = request.getParameter("correo");
        String mensaje = "";

        try {
            if (cedulaStr == null || cedulaStr.trim().isEmpty()) {
                mensaje = "La cédula es requerida";
                mostrarFormulario(response, cedulaStr, nombre, telefono, direccion, correo, mensaje, false);
                return;
            }

            int cedula = Integer.parseInt(cedulaStr.trim());
            Usuario usuario = new Usuario();
            
            if (nombre == null || nombre.trim().isEmpty()) {
                mensaje = "El nombre es requerido";
            } else if (telefono == null || telefono.trim().isEmpty()) {
                mensaje = "El teléfono es requerido";
            } else if (direccion == null || direccion.trim().isEmpty()) {
                mensaje = "La dirección es requerida";
            } else if (correo == null || correo.trim().isEmpty()) {
                mensaje = "El correo electrónico es requerido";
            } else if (!usuario.validarEmail(correo.trim())) {
                mensaje = "El correo electrónico no es válido";
            } else if (!usuario.validarCedula(cedula)) {
                mensaje = "La cédula no es válida";
            } else {
                Usuario usuarioExistente = eUsuario.obtenerUsuarioPorCedula(cedula);
                
                if (usuarioExistente == null) {
                    String resultado = eUsuario.insertarUsuario(
                        nombre.trim(), 
                        correo.trim(), 
                        telefono.trim(), 
                        direccion.trim(), 
                        "0000", 
                        cedula
                    );
                    if (!"OK".equals(resultado)) {
                        mensaje = "Error al registrar usuario: " + resultado;
                    }
                }
                
                if (mensaje.isEmpty()) {
                    HttpSession session = request.getSession();
                    session.setAttribute("cedulaUsuario", cedula);
                    session.setAttribute("nombreUsuario", nombre.trim());
                    session.setAttribute("telefonoUsuario", telefono.trim());
                    session.setAttribute("direccionUsuario", direccion.trim());
                    session.setAttribute("correoUsuario", correo.trim());
                    session.setAttribute("reservaPorEmpleado", true);
                    
                    response.sendRedirect("catalogo");
                    return;
                }
            }
        } catch (NumberFormatException e) {
            mensaje = "La cédula debe ser un número válido";
        } catch (Exception e) {
            mensaje = "Error al procesar la solicitud: " + e.getMessage();
        }
        
        mostrarFormulario(response, cedulaStr, nombre, telefono, direccion, correo, mensaje, false);
    }

    private void mostrarFormulario(HttpServletResponse response, 
            String cedula, String nombre, String telefono, String direccion, String correo, String mensaje, boolean clienteEncontrado)
            throws IOException {
        
        response.setContentType("text/html;charset=UTF-8");
        PrintWriter out = response.getWriter();

        cedula = cedula != null ? cedula : "";
        nombre = nombre != null ? nombre : "";
        telefono = telefono != null ? telefono : "";
        direccion = direccion != null ? direccion : "";
        correo = correo != null ? correo : "";
        mensaje = mensaje != null ? mensaje : "";

        out.println("<!DOCTYPE html>");
        out.println("<html lang='es' data-bs-theme='light'>");
        out.println("<head>");
        out.println("<meta charset='UTF-8'>");
        out.println("<meta name='viewport' content='width=device-width, initial-scale=1.0'>");
        out.println("<title>Registro de Cliente | Camaleon Reserva</title>");
        out.println("<link href='https://cdn.jsdelivr.net/npm/bootstrap@5.3.0/dist/css/bootstrap.min.css' rel='stylesheet'>");
        out.println("<link rel='stylesheet' href='https://cdn.jsdelivr.net/npm/bootstrap-icons@1.10.0/font/bootstrap-icons.css'>");
        out.println("<link href='https://fonts.googleapis.com/css2?family=Poppins:wght@300;400;500;600&display=swap' rel='stylesheet'>");
        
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
        out.println("  max-width: 700px;");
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
        out.println(".search-container {");
        out.println("  margin-bottom: 2rem;");
        out.println("}");
        out.println(".search-input {");
        out.println("  padding-left: 40px;");
        out.println("  border-radius: 50px !important;");
        out.println("}");
        out.println(".search-icon {");
        out.println("  position: absolute;");
        out.println("  left: 15px;");
        out.println("  top: 50%;");
        out.println("  transform: translateY(-50%);");
        out.println("  color: var(--secondary);");
        out.println("}");
        out.println(".search-btn {");
        out.println("  border-radius: 50px !important;");
        out.println("  padding-left: 1.5rem;");
        out.println("  padding-right: 1.5rem;");
        out.println("}");
        out.println(".cliente-encontrado {");
        out.println("  background-color: var(--primary-light);");
        out.println("  border: 1px solid var(--primary);");
        out.println("}");
        out.println("</style>");
        out.println("</head>");
        
        out.println("<body>");
        out.println("<div class='container py-4'>");
        out.println("<div class='form-container'>");
        
        out.println("<div class='form-header'>");
        out.println("<h1 class='text-center'><i class='bi bi-person-plus me-2'></i>Registro de Cliente</h1>");
        out.println("<p class='text-center text-muted'>Complete los datos del cliente para realizar la reserva</p>");
        out.println("</div>");
        
        if (!mensaje.isEmpty()) {
            String alertClass = mensaje.toLowerCase().contains("encontrado") ? "alert-success" : "alert-danger";
            out.println("<div class='alert " + alertClass + " alert-dismissible fade show'>");
            out.println("<i class='bi bi-" + (mensaje.toLowerCase().contains("encontrado") ? "check-circle" : "exclamation-triangle") + " me-2'></i>");
            out.println(mensaje);
            out.println("<button type='button' class='btn-close' data-bs-dismiss='alert' aria-label='Close'></button>");
            out.println("</div>");
        }

        out.println("<form method='POST' action='reservar-cliente'>");
        out.println("<div class='search-container mb-4'>");
        out.println("<div class='row g-2'>");
        out.println("<div class='col-md-8'>");
        out.println("<div class='position-relative'>");
        out.println("<i class='bi bi-search search-icon'></i>");
        out.println("<input type='text' class='form-control search-input' name='cedulaBusqueda' ");
        out.println("placeholder='Ingrese número de cédula para buscar' value='" + cedula + "'>");
        out.println("</div>");
        out.println("</div>");
        out.println("<div class='col-md-4'>");
        out.println("<button type='submit' name='action' value='buscar' class='btn btn-primary w-100 search-btn'>");
        out.println("<i class='bi bi-search me-1'></i> Buscar</button>");
        out.println("</div>");
        out.println("</div>");
        out.println("</div>");
        out.println("</form>");

        out.println("<form method='POST' action='reservar-cliente'>");
        out.println("<div class='row g-3'>");
        out.println("<div class='col-md-6'>");
        out.println("<label class='form-label'>Nombre completo *</label>");
        out.println("<input type='text' class='form-control" + (clienteEncontrado ? " cliente-encontrado" : "") + "' name='nombre' value='" + nombre + "' required>");
        out.println("</div>");

        out.println("<div class='col-md-6'>");
        out.println("<label class='form-label'>Cédula *</label>");
        out.println("<input type='text' class='form-control" + (clienteEncontrado ? " cliente-encontrado" : "") + "' name='cedula' value='" + cedula + "' required>");
        out.println("</div>");

        out.println("<div class='col-md-6'>");
        out.println("<label class='form-label'>Teléfono *</label>");
        out.println("<input type='text' class='form-control" + (clienteEncontrado ? " cliente-encontrado" : "") + "' name='telefono' value='" + telefono + "' required>");
        out.println("</div>");

        out.println("<div class='col-md-6'>");
        out.println("<label class='form-label'>Correo electrónico *</label>");
        out.println("<input type='email' class='form-control" + (clienteEncontrado ? " cliente-encontrado" : "") + "' name='correo' value='" + correo + "' required>");
        out.println("</div>");

        out.println("<div class='col-12'>");
        out.println("<label class='form-label'>Dirección *</label>");
        out.println("<input type='text' class='form-control" + (clienteEncontrado ? " cliente-encontrado" : "") + "' name='direccion' value='" + direccion + "' required>");
        out.println("</div>");

        out.println("<div class='col-12 mt-4'>");
        out.println("<div class='d-grid gap-2 d-md-flex justify-content-md-end'>");
        out.println("<a href='catalogo' class='btn btn-outline-secondary me-md-2'>");
        out.println("<i class='bi bi-arrow-left me-1'></i> Cancelar</a>");
        out.println("<button type='submit' name='action' value='reservar' class='btn btn-primary'>");
        out.println("<i class='bi bi-check-circle me-1'></i> " + (clienteEncontrado ? "Continuar" : "Registrar y Continuar") + "</button>");
        out.println("</div>");
        out.println("</div>");
        
        out.println("</div>");
        out.println("</form>");
        out.println("</div>");
        out.println("</div>");
        
        out.println("<script src='https://cdn.jsdelivr.net/npm/bootstrap@5.3.0/dist/js/bootstrap.bundle.min.js'></script>");
        out.println("<script>");
        out.println("document.addEventListener('DOMContentLoaded', function() {");
        out.println("  const searchInput = document.querySelector('input[name=\"cedulaBusqueda\"]');");
        out.println("  if (searchInput) searchInput.focus();");
        out.println("});");
        out.println("</script>");
        
        out.println("</body>");
        out.println("</html>");
    }
}