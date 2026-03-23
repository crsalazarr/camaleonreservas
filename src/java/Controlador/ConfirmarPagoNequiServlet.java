package Controlador;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.*;
import java.io.IOException;
import java.io.PrintWriter;

@WebServlet(name = "ConfirmarPagoNequiServlet", urlPatterns = {"/confirmar-pago-nequi"})
public class ConfirmarPagoNequiServlet extends HttpServlet {

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        HttpSession session = request.getSession(false);
        if (session == null || session.getAttribute("cedulaUsuario") == null) {
            response.sendRedirect(request.getContextPath() + "/Login.html");
            return;
        }

        if (session.getAttribute("pagoPendiente") == null) {
            session.setAttribute("error", "No hay un pago pendiente de confirmación");
            response.sendRedirect(request.getContextPath() + "/catalogo");
            return;
        }

        String idReservaParam = request.getParameter("idReserva");
        Double monto = (Double) session.getAttribute("montoPago");
        String referencia = (String) session.getAttribute("referenciaPago");

        if (monto == null || referencia == null) {
            session.setAttribute("error", "Sesión de pago inválida o expirada");
            response.sendRedirect(request.getContextPath() + "/metodo-pago" + 
                (idReservaParam != null && !"new".equals(idReservaParam) ? "?idReserva=" + idReservaParam : ""));
            return;
        }

        String nombreUsuario = (String) session.getAttribute("nombreUsuario");
        String imagenPerfilUrl = (String) session.getAttribute("imagenPerfilUrl");
        if (imagenPerfilUrl == null) {
            imagenPerfilUrl = "https://cdn-icons-png.flaticon.com/512/149/149071.png";
        }

        response.setContentType("text/html;charset=UTF-8");
        PrintWriter out = response.getWriter();

        out.println("<!DOCTYPE html>");
        out.println("<html lang='es' data-bs-theme='light'>");
        out.println("<head>");
        out.println("<meta charset='UTF-8'>");
        out.println("<meta name='viewport' content='width=device-width, initial-scale=1.0'>");
        out.println("<title>Confirmar Pago Nequi | Camaleon Reserva</title>");
        out.println("<link href='https://cdn.jsdelivr.net/npm/bootstrap@5.3.0/dist/css/bootstrap.min.css' rel='stylesheet'>");
        out.println("<link rel='stylesheet' href='https://cdn.jsdelivr.net/npm/bootstrap-icons@1.10.0/font/bootstrap-icons.css'>");
        out.println("<link href='https://fonts.googleapis.com/css2?family=Poppins:wght@300;400;500;600&display=swap' rel='stylesheet'>");
        out.println("<style>");
        out.println("body { font-family: 'Poppins', sans-serif; background-color: #f5f7fa; }");
        out.println(".payment-container { background: white; border-radius: 12px; box-shadow: 0 8px 24px rgba(0,0,0,0.08); padding: 2rem; }");
        out.println(".nequi-logo { width: 120px; margin-bottom: 1rem; }");
        out.println(".btn-nequi { background-color: #7D1FA6; color: white; border-color: #7D1FA6; }");
        out.println(".btn-nequi:hover { background-color: #6a1a8f; border-color: #6a1a8f; color: white; }");
        out.println(".alert-info { background-color: #e0f7f6; border-color: #15b5b0; color: #0c6e6b; }");
        out.println("@media (max-width: 768px) {");
        out.println("  .payment-container { padding: 1.5rem; }");
        out.println("}");
        out.println("</style>");
        out.println("</head>");
        out.println("<body>");

        out.println("<nav class='navbar navbar-expand-lg navbar-light bg-white'>");
        out.println("<div class='container'>");
        out.println("<a class='navbar-brand fw-bold' href='catalogo' style='color: #15b5b0'>");
        out.println("<i class='bi bi-box-seam me-2'></i>Camaleon Reserva");
        out.println("</a>");
        out.println("<div class='d-flex align-items-center'>");
        out.println("<a href='notificaciones' class='mx-2 text-secondary'><i class='bi bi-bell fs-5'></i></a>");
        out.println("<a href='mis-reservas' class='mx-2 text-secondary'><i class='bi bi-calendar-check fs-5'></i></a>");
        out.println("<a href='perfil' class='mx-2'><img src='"+imagenPerfilUrl+"' class='rounded-circle' width='40' height='40' onerror=\"this.src='https://cdn-icons-png.flaticon.com/512/149/149071.png'\"></a>");
        out.println("<span class='ms-2 d-none d-md-inline fw-medium'>"+nombreUsuario+"</span>");
        out.println("</div>");
        out.println("</div>");
        out.println("</nav>");

        out.println("<div class='container my-5'>");
        out.println("<div class='row justify-content-center'>");
        out.println("<div class='col-lg-6'>");
        out.println("<div class='payment-container'>");
        
        out.println("<div class='text-center mb-4'>");
        out.println("<img src='https://images.seeklogo.com/logo-png/40/2/nequi-logo-png_seeklogo-404357.png' alt='Nequi' class='nequi-logo'>");
        out.println("<h3 class='fw-bold'>Confirmar Pago con Nequi</h3>");
        out.println("</div>");
        
        out.println("<div class='alert alert-info mb-4'>");
        out.println("<p class='mb-2'><strong>Referencia:</strong> " + referencia + "</p>");
        out.println("<p class='mb-2'><strong>Monto a pagar:</strong> $" + String.format("%,.2f", monto) + "</p>");
        out.println("<p class='mb-0'>Ingresa tu número de teléfono Nequi y el código de confirmación que recibirás por SMS.</p>");
        out.println("</div>");
        
        if (session.getAttribute("error") != null) {
            out.println("<div class='alert alert-danger mb-4'>" + session.getAttribute("error") + "</div>");
            session.removeAttribute("error");
        }
        
        out.println("<form method='POST' action='metodo-pago'>");
        out.println("<input type='hidden' name='action' value='confirmarPagoNequi'>");
        out.println("<input type='hidden' name='idReserva' value='" + idReservaParam + "'>");
        
        out.println("<div class='mb-3'>");
        out.println("<label for='telefono' class='form-label fw-medium'>Número de teléfono Nequi</label>");
        out.println("<input type='tel' class='form-control' id='telefono' name='telefono' pattern='[0-9]{10}' required placeholder='Ejemplo: 3101234567'>");
        out.println("<div class='form-text'>Debe ser un número registrado en Nequi</div>");
        out.println("</div>");
        
        out.println("<div class='mb-4'>");
        out.println("<label for='codigo_confirmacion' class='form-label fw-medium'>Código de confirmación</label>");
        out.println("<input type='text' class='form-control' id='codigo_confirmacion' name='codigo_confirmacion' required placeholder='Ingresa el código de 6 dígitos'>");
        out.println("<div class='form-text'>Revisa tu aplicación Nequi o mensaje SMS</div>");
        out.println("</div>");
        
        out.println("<div class='d-grid gap-2'>");
        out.println("<button type='submit' class='btn btn-nequi btn-lg'>");
        out.println("<i class='bi bi-check-circle me-2'></i>Confirmar Pago");
        out.println("</button>");
        out.println("<a href='metodo-pago" + (idReservaParam != null && !"new".equals(idReservaParam) ? "?idReserva=" + idReservaParam : "") + "' class='btn btn-outline-secondary'>");
        out.println("<i class='bi bi-arrow-left me-2'></i>Volver atrás");
        out.println("</a>");
        out.println("</div>");
        out.println("</form>");
        
        out.println("</div>");
        out.println("</div>");
        out.println("</div>");
        out.println("</div>");
        
        out.println("<script src='https://cdn.jsdelivr.net/npm/bootstrap@5.3.0/dist/js/bootstrap.bundle.min.js'></script>");
        out.println("<script>");
        out.println("document.getElementById('telefono').addEventListener('input', function(e) {");
        out.println("  this.value = this.value.replace(/[^0-9]/g, '');");
        out.println("});");
        out.println("</script>");
        out.println("</body>");
        out.println("</html>");
    }
}