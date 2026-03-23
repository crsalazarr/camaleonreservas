/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package interfaces;

/**
 *
 * @author USUARIO
 */

import logica.Pago;
import java.util.Date;
import logica.Factura;

public interface IFactura {
    String insertarFactura(Factura factura);
    Factura obtenerFacturaPorId(int idPago); // Método faltante
}
