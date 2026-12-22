package it.atakit.plugin;

/**
 * Pruebas del diccionario en el PC, sin Android: herramientas/probar.sh
 */
public class DiccionarioTest {

    private static int fallos = 0;

    private static void igual(String esperado, String real, String caso) {
        boolean ok = esperado == null ? real == null : esperado.equals(real);
        System.out.println((ok ? "ok    " : "FALLO ") + caso + (ok ? "" : "\n      esperado: " + esperado + "\n      obtenido: " + real));
        if (!ok)
            fallos++;
    }

    public static void main(String[] args) {
        Diccionario d = new Diccionario();
        d.anadir("Settings", "Ajustes");
        d.anadir("Preferencias de sabueso", "Preferencias de Bloodhound");
        d.anadir("Bloodhound Preferences", "Preferencias de Bloodhound");
        d.anadir("Exported ", "Exportado ");
        d.anadir("Delete %s?", "¿Eliminar %s?");
        d.anadir("Remove '%1$s' from %2$s: %3$s?", "¿Quitar '%1$s' de %2$s: %3$s?");
        d.anadir("Downloading %1$s from %2$s", "Descargando %1$s de %2$s");
        d.anadir("Loading… %d%%", "Cargando… %d%%");
        d.anadir("%s", "%s");
        d.anadir("%1$s %2$s", "%2$s %1$s");
        d.anadir("Cancel", "Cancelar");
        d.anadir("My Preferences", "Mis preferencias");
        d.anadir("%d Items", "%d elementos");
        d.anadir("%s MB cached", "%s MB en caché");
        d.anadir("Last Updated: ", "Última actualización: ");
        d.anadir("%dh %dm ago", "hace %dh %dm");
        d.anadir("%d Items (%d including sub-items)", "%d elementos (%d con subelementos)");
        d.anadir("Route ", "Ruta ");
        d.anadir("Network", "Red");
        d.anadir("Select ", "Elegir ");
        d.anadir("Select", "Seleccionar");
        d.anadir("Red", "Rojo");
        d.anadir("Heading", "Rumbo");
        d.anadirLocal("Title", "Encabezado", "Cabecera");
        d.anadirLocal("Heading", "Encabezado", "Rumbo");
        d.anadirLocal("Settings", "Settings", "Otra cosa");
        d.ordenar();

        igual("Ajustes", d.traducir("Settings"), "exacto");
        igual("Preferencias de Bloodhound", d.traducir("Preferencias de sabueso"), "desde la traducción automática de ATAK");
        igual("  Ajustes ", d.traducir("  Settings "), "conserva espacios alrededor");
        igual(null, d.traducir("Preferencias de Bloodhound"), "no retraduce su propia salida");
        igual(null, d.traducir("ALPHA-1"), "texto desconocido");
        igual("Exportado mapa.kmz", d.traducir("Exported mapa.kmz"), "prefijo concatenado");
        igual("¿Eliminar Ruta 1?", d.traducir("Delete Ruta 1?"), "hueco %s");
        igual("¿Eliminar Cancelar?", d.traducir("Delete Cancel?"), "hueco con texto de ATAK");
        igual("¿Quitar 'a.jpg' de Data Package: DP1?", d.traducir("Remove 'a.jpg' from Data Package: DP1?"), "huecos posicionales");
        igual("Descargando x.zip de BRAVO", d.traducir("Downloading x.zip from BRAVO"), "dos huecos");
        igual("Cargando… 45%", d.traducir("Loading… 45%"), "porcentaje literal");
        igual(null, d.traducir("hola mundo"), "no aplica patrones sin texto fijo");
        igual("Ajustes/Mis preferencias", d.traducir("Settings/My Preferences"), "ruta de menús");
        igual(null, d.traducir("Settings/ALPHA-1"), "ruta con un trozo desconocido");
        igual(null, d.traducir("km/h"), "no parte unidades");
        igual("4 elementos", d.traducir("4 Items"), "%d con número");
        igual("9.1 MB en caché ", d.traducir("9.1 MB cached "), "patrón con espacio al final");
        igual("Última actualización: hace 2h 2m", d.traducir("Last Updated: 2h 2m ago"), "patrón dentro de un hueco");
        igual(null, d.traducir("Mis Items"), "%d no atrapa palabras");
        igual("3 elementos (9 con subelementos)", d.traducir("3 Items (9 including sub-items)"), "dos %d");

        igual(null, d.traducir("Route 1"), "no cambia nombres del usuario");
        igual("Ruta ", d.traducir("Route "), "prefijo suelto sin completar");
        igual("Seleccionar", d.traducir("Select"), "el exacto manda sobre el recortado");
        igual("Rojo", d.traducir("Red"), "texto en inglés igual a otra traducción");
        igual("Cabecera", d.traducir("Encabezado"), "texto local ambiguo: gana el primero");
        d.anadirLocal("Network", "Red", "Red");
        igual(null, d.traducir("Red"), "texto local que ya está bien");

        System.out.println(fallos == 0 ? "\nTodo bien" : "\n" + fallos + " fallos");
        System.exit(fallos == 0 ? 0 : 1);
    }
}
