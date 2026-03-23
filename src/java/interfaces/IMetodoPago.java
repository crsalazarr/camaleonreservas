/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package interfaces;

/**
 *
 * @author USUARIO
 */
import logica.*;
import java.util.List;

public interface IMetodoPago {
    List<MetodoPago> listarmetodos();
    MetodoPago definirmetodo(String nombremetodopago, String descripcionmetodopago);
    boolean actualizarmetodo(String nombremetodopago, String descripcionmetodopago, String estadometodopago);
    MetodoPago buscarmetodo(String nombremetodopago);
}
