package Controlador;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.*;
import java.io.IOException;
import java.time.LocalDate;

@WebServlet(name = "ActualizarFechasServlet", urlPatterns = {"/actualizar-fechas"})
public class ActualizarFechasServlet extends HttpServlet {
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        HttpSession session = request.getSession();
        
        String fechaInicio = request.getParameter("fechaInicio");
        String fechaFin = request.getParameter("fechaFin");
        
        // Validar fechas
        if (fechaInicio == null || fechaFin == null) {
            session.setAttribute("error", "Fechas inválidas");
            response.sendRedirect(request.getContextPath() + "/catalogo");
            return;
        }
        
        // Guardar en sesión
        session.setAttribute("fechaInicio", fechaInicio);
        session.setAttribute("fechaFin", fechaFin);
        
        response.sendRedirect(request.getContextPath() + "/catalogo");
    }
}