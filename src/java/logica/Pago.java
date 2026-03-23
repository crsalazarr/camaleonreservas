package logica;

import interfaces.IPago;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.Date;
import persistencia.EPago;

public class Pago implements IPago{

    // Atributos públicos, sin getter ni setter
    public int pkidpago;
    public Date fechapago;
    public double porcentaje;
    public int fkidreserva;      // ID de la reserva asociada
    public double fkidmetodopago;   // ID del método de pago asociado
    public double montopago;

    // Constructor vacío
    public Pago() {}

    // Constructor con parámetros para realizar pago
    public Pago(double montopago, int fkidmetodopago) {
        this.montopago = montopago;
        this.fkidmetodopago = fkidmetodopago;
        this.fechapago = new Date(); // Fecha actual
        this.porcentaje = 0.0;       // Por defecto
    }

    // Métodos

    @Override
   public int insertarPago(Connection con, Pago pago, String descripcion) throws SQLException {
        EPago epago = new EPago();
        return epago.insertPago(con, pago, descripcion);
    }

    public int getPkidpago() {
        return pkidpago;
    }

    public void setPkidpago(int pkidpago) {
        this.pkidpago = pkidpago;
    }

    public Date getFechapago() {
        return fechapago;
    }

    public void setFechapago(Date fechapago) {
        this.fechapago = fechapago;
    }

    public double getPorcentaje() {
        return porcentaje;
    }

    public void setPorcentaje(double porcentaje) {
        this.porcentaje = porcentaje;
    }

    public int getFkidreserva() {
        return fkidreserva;
    }

    public void setFkidreserva(int fkidreserva) {
        this.fkidreserva = fkidreserva;
    }

    public double getFkidmetodopago() {
        return fkidmetodopago;
    }

    public void setFkidmetodopago(double fkidmetodopago) {
        this.fkidmetodopago = fkidmetodopago;
    }

    public double getMontopago() {
        return montopago;
    }

    public void setMontopago(double montopago) {
        this.montopago = montopago;
    }

  

 
}
