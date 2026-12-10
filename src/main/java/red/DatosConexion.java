package red;

public class DatosConexion {
    private final String ipServidor;
    private final int puertoServidor;
    private final String ipLocal;
    private final int puertoLocal;
    private final String nombre;

    public DatosConexion(String ipServidor, int puertoServidor, String ipLocal, int puertoLocal, String nombre) {
        this.ipServidor = ipServidor;
        this.puertoServidor = puertoServidor;
        this.ipLocal = ipLocal;
        this.puertoLocal = puertoLocal;
        this.nombre = nombre.trim();
    }

    public String getIpServidor() { return ipServidor; }
    public int getPuertoServidor() { return puertoServidor; }
    public String getIpLocal() { return ipLocal; }
    public int getPuertoLocal() { return puertoLocal; }
    public String getNombre() { return nombre; }
}