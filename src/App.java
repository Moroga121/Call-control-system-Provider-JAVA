import java.io.*;
import java.net.ServerSocket;
import java.net.Socket;
import java.sql.*;

import com.fasterxml.jackson.databind.ObjectMapper;

public class App {


    public static void main(String[] args) {
   try {
            ServerSocket serverSocket = new ServerSocket(9090);
            System.out.println("Servidor esperando conexión...");

            while (true) {
                Socket socket = serverSocket.accept();
                System.out.println("Conexión aceptada");

                try (
                        BufferedReader in = new BufferedReader(new InputStreamReader(socket.getInputStream()));
                        PrintWriter out = new PrintWriter(socket.getOutputStream(), true)) {
                    String jsonLine = in.readLine(); 
                    System.out.println("JSON recibido: " + jsonLine);

                    // Parsear con Jackson
                    ObjectMapper mapper = new ObjectMapper();
                    Persona transaccion = mapper.readValue(jsonLine, Persona.class);

                    App objApp = new App();
                    String respuesta;

                    if ("consulta".equalsIgnoreCase(transaccion.getTipoTransaccion())) {
                        // Solo si es una consulta de saldo
                        respuesta = objApp.ConsultarSaldo(Long.parseLong(transaccion.getNumTel()));
                        System.out.println("Respuesta del saldo: " + respuesta);
                    } else if ("finalizacion".equalsIgnoreCase(transaccion.getTipoTransaccion())) {
                        // Finalización registrar llamada completada
                        System.out.println("Registrando llamada finalizada...");

                        String duracion = transaccion.getduracion(); 
                        respuesta = objApp.registrarLlamadaFinal(
                                Long.parseLong(transaccion.getNumTel()),
                                Long.parseLong(transaccion.getNumTelDest()), 
                                duracion,
                                transaccion.getTipo_llamada(),
                                transaccion.getTipoTransaccion(),
                                transaccion.getTipoTelefono());

                        System.out.println("Respuesta registro finalización: " + respuesta);
                    } else {
                        System.out.println("Iniciando llamada...");

                        respuesta = objApp.VerificarSaldoDuracion(
                                Long.parseLong(transaccion.getNumTel()),
                                transaccion.getTipo_llamada(),
                                transaccion.getTipoTelefono(),
                                transaccion.getPrefijo());

                        System.out.println("Respuesta llamada: " + respuesta);
                    }

                    // Enviar respuesta
                    out.println(respuesta);

                } catch (Exception e) {
                    e.printStackTrace();
                }

                socket.close();
            }

        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    public String VerificarSaldoDuracion(long num, String t_llamda, String t_tel, String pre) {
        String url = "jdbc:sqlserver://localhost:1433;databaseName=Proyecto_Progra;user=Proveedor;password=Proveedor1;loginTimeout=5;encrypt=true;trustServerCertificate=true";
        try (Connection conn = DriverManager.getConnection(url);
                CallableStatement cstmt = conn.prepareCall("{call dbo.Calcular_Tiempo_Llam(?, ?, ?, ?, ?,?, ?)}")) {

            // Parámetros de entrada
            cstmt.setLong(1, num);
            cstmt.setString(2, t_llamda);
            // Enviar tipo telefono si es necesario y si no lo es manda null
            if (t_tel != null && !t_tel.isEmpty()) {
                cstmt.setString(3, t_tel);
            } else {
                cstmt.setNull(3, Types.VARCHAR);
            }
            // Enviar prefijo si es necesario si no lo es manda null
            if (pre != null && !pre.isEmpty()) {
                cstmt.setString(4, pre);
            } else {
                cstmt.setNull(4, Types.VARCHAR);
            }
            // Registrar parámetros de salida
            cstmt.registerOutParameter(5, Types.VARCHAR);
            cstmt.registerOutParameter(6, Types.VARCHAR);
            cstmt.registerOutParameter(7, Types.VARCHAR);
            boolean hasResults = cstmt.execute();
            // Procesar resultados si es necesario
            while (hasResults) {
                try (ResultSet rs = cstmt.getResultSet()) {
                }
                hasResults = cstmt.getMoreResults();
            }

            // Obtener parámetros de salida despues de la ejecución
            return String.format(
                    "{\"estado\": \"%s\", \"tarifa\": \"%s\", \"tiempo_maximo\": \"%s\"}",
                    cstmt.getString(5),
                    cstmt.getString(6),
                    cstmt.getString(7));

        } catch (SQLException ex) {
            String errorMsg = String.format(
                    "{\"status\": \"ERROR\", \"mensaje\": \"%s\"}",
                    ex.getMessage().replace("\"", "\\\""));
            System.out.println(errorMsg);
            return errorMsg;
        }
    }

    // Método para Consulta de Saldo

    public String ConsultarSaldo(long numeroTelefono) {
        String url = "jdbc:sqlserver://localhost:1433;databaseName=Proyecto_Progra;user=Proveedor;password=Proveedor1;encrypt=true;trustServerCertificate=true";

        try (Connection conn = DriverManager.getConnection(url);
                CallableStatement cstmt = conn.prepareCall("{call SP_Consulta_Saldo(?, ?, ?)}")) {

            // Parámetro de entrada
            cstmt.setLong(1, numeroTelefono);

            // Parámetros de salida
            cstmt.registerOutParameter(2, Types.VARCHAR); 
            cstmt.registerOutParameter(3, Types.VARCHAR); 

            cstmt.execute();

            String estado = cstmt.getString(2);
            String saldo = cstmt.getString(3);

            if ("OK".equalsIgnoreCase(estado)) {
                return String.format("{\"status\": \"OK\", \"saldo\": \"%s\"}", saldo);
            } else {
                return String.format("{\"status\": \"ERROR\", \"mensaje\": \"%s\"}", saldo);
            }

        } catch (SQLException e) {
            e.printStackTrace();
            return String.format("{\"status\": \"ERROR\", \"mensaje\": \"%s\"}", e.getMessage());
        }
    }

    public String registrarLlamadaFinal(long numeroTelefono,long telefonoDestino,String Duracion_Llamada,String tipoLlamada,String tipoTransaccion,String tipoTelefono) {

    String url = "jdbc:sqlserver://localhost:1433;databaseName=Proyecto_Progra;user=Proveedor;password=Proveedor1;encrypt=true;trustServerCertificate=true";

    try (Connection conn = DriverManager.getConnection(url);
         CallableStatement cstmt = conn.prepareCall("{call SP_Registrar_Llamada(?, ?, ?, ?, ?, ?, ?, ?)}")) {

        // Entradas
        cstmt.setLong(1, numeroTelefono);
        cstmt.setLong(2, telefonoDestino);
        cstmt.setInt(3, Integer.parseInt(Duracion_Llamada));       
        cstmt.setString(4, tipoLlamada); 
        cstmt.setString(5, tipoTransaccion); 
        cstmt.setString(6, tipoTelefono);    

        // Salidas
        cstmt.registerOutParameter(7, Types.VARCHAR); 
        cstmt.registerOutParameter(8, Types.VARCHAR); 

        cstmt.execute();

        // Obtener respuesta
        String estado = cstmt.getString(7);
        String mensaje = cstmt.getString(8);


        return String.format("{\"estado\": \"%s\", \"mensaje\": \"%s\"}", estado, mensaje);

    } catch (SQLException e) {
        e.printStackTrace();
        return String.format("{\"estado\": \"ERROR\", \"mensaje\": \"%s\"}", e.getMessage().replace("\"", "'"));
    }
    
}
        
}

