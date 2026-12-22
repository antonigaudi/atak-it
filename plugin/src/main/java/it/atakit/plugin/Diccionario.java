package it.atakit.plugin;

import android.content.Context;
import android.content.res.Configuration;
import android.content.res.Resources;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Traducciones indexadas por el texto que muestra ATAK.
 *
 * El fichero assets/it.json guarda la traducción al italiano por nombre de recurso.
 * Al cargar, se consulta a ATAK qué texto tiene cada recurso, en inglés y en el
 * idioma actual del dispositivo, y los dos se asocian a nuestra traducción. Así el
 * plugin funciona con Android en italiano, en inglés o en cualquier otro idioma
 * para el que ATAK traiga su propia traducción.
 */
final class Diccionario {

    /** Especificador de formato de Java: %s, %d, %1$s, %.1f, %%… */
    private static final Pattern SPEC = Pattern.compile(
            "%(?:(\\d+)\\$)?[-#+ 0,(]*\\d*(?:\\.\\d+)?([a-zA-Z%])");

    private final Map<String, String> exactos = new HashMap<>();
    /** Claves de "exactos" que salen de quitar los espacios a otro texto. */
    private final Set<String> recortados = new HashSet<>();
    private final List<Patron> patrones = new ArrayList<>();
    private final Set<String> conFormato = new HashSet<>();
    private final Set<String> salidas = new HashSet<>();
    /** Textos de ATAK en el idioma del dispositivo, cuando no es el inglés. */
    private final Set<String> locales = new HashSet<>();
    private final Map<String, String> cache = new LinkedHashMap<String, String>(256, 0.75f, true) {
        @Override
        protected boolean removeEldestEntry(Map.Entry<String, String> e) {
            return size() > 2000;
        }
    };
    private static final String SIN_TRADUCCION = "\u0000";

    /**
     * Prefijos de una sola palabra que ATAK completa con un nombre o un número. Los
     * demás ("Route ", "Move ", "Type "…) no se usan como prefijo: cambiarían los
     * nombres que pone el usuario, como una ruta llamada "Route 1".
     */
    private static final Set<String> PREFIJOS_SUELTOS = new HashSet<>(Arrays.asList(
            "Attached", "Delete", "Direction", "Duration", "ELEVATION", "Export", "Exported",
            "Exporting", "Imported", "Importing", "Invalid", "Radius", "Remove", "Searching",
            "Version"));

    private int nStrings, nArrays;

    static Diccionario cargar(Context plugin, Context host) throws Exception {
        JSONObject json = new JSONObject(leer(plugin.getAssets().open("it.json")));
        Diccionario d = new Diccionario();

        Resources actual = host.getResources();
        Configuration cfg = new Configuration(actual.getConfiguration());
        cfg.setLocale(Locale.ENGLISH);
        Resources ingles = host.createConfigurationContext(cfg).getResources();
        String pkg = host.getPackageName();

        JSONObject strings = json.optJSONObject("strings");
        if (strings == null)
            strings = new JSONObject();
        JSONObject arrays = json.optJSONObject("arrays");
        if (arrays == null)
            arrays = new JSONObject();

        // Textos que ATAK escribe directamente en su código, sin recurso:
        // texto original en inglés -> traducción.
        JSONObject codigo = json.optJSONObject("codigo");
        if (codigo != null) {
            Iterator<String> it = codigo.keys();
            while (it.hasNext()) {
                String en = it.next();
                d.anadir(en, codigo.getString(en));
            }
        }

        // Primero lo que ATAK muestra en este dispositivo. Su traducción automática usa a
        // veces la misma palabra para textos distintos ("Título" es Title y Heading):
        // se queda el primero, así que los recursos de "preferidos" van delante.
        JSONArray preferidos = json.optJSONArray("preferidos");
        for (int i = 0; preferidos != null && i < preferidos.length(); i++) {
            String nombre = preferidos.getString(i);
            int id = actual.getIdentifier(nombre, "string", pkg);
            if (id != 0 && strings.has(nombre))
                d.anadirLocal(ingles.getString(id), actual.getString(id), strings.getString(nombre));
        }
        d.anadirRecursos(strings, arrays, ingles, actual, pkg);
        d.anadirRecursos(strings, arrays, ingles, null, pkg);

        d.ordenar();
        return d;
    }

    /** Añade los textos en inglés o, si se indica "actual", los del idioma del dispositivo. */
    private void anadirRecursos(JSONObject strings, JSONObject arrays, Resources ingles,
            Resources actual, String pkg) throws Exception {
        Iterator<String> it = strings.keys();
        while (it.hasNext()) {
            String nombre = it.next();
            String t = strings.getString(nombre);
            int id = ingles.getIdentifier(nombre, "string", pkg);
            if (id == 0 || t.isEmpty())
                continue;
            if (actual == null) {
                anadir(ingles.getString(id), t);
                nStrings++;
            } else {
                anadirLocal(ingles.getString(id), actual.getString(id), t);
            }
        }

        it = arrays.keys();
        while (it.hasNext()) {
            String nombre = it.next();
            JSONArray lista = arrays.getJSONArray(nombre);
            int id = ingles.getIdentifier(nombre, "array", pkg);
            if (id == 0)
                continue;
            String[] en = ingles.getStringArray(id);
            String[] cur = actual == null ? en : actual.getStringArray(id);
            for (int i = 0; i < lista.length(); i++) {
                String t = lista.optString(i, "");
                if (t.isEmpty() || i >= cur.length)
                    continue;
                if (actual == null)
                    anadir(en[i], t);
                else
                    anadirLocal(i < en.length ? en[i] : null, cur[i], t);
            }
            if (actual == null)
                nArrays++;
        }
    }

    /** Añade el texto que ATAK muestra en el idioma del dispositivo, si no es el inglés. */
    void anadirLocal(String en, String local, String trad) {
        if (local == null)
            return;
        if (!local.equals(en)) {
            locales.add(local);
            locales.add(local.trim());
        }
        anadir(local, trad);
    }

    /** Los patrones más específicos (más texto fijo) se prueban antes. */
    void ordenar() {
        Collections.sort(patrones, (a, b) -> b.literal - a.literal);
    }

    String resumen() {
        return nStrings + " textos, " + nArrays + " listas, " + exactos.size()
                + " entradas exactas, " + patrones.size() + " patrones";
    }

    void anadir(String origen, String trad) {
        if (origen == null || origen.isEmpty() || origen.equals(trad))
            return;
        salidas.add(trad);
        salidas.add(trad.trim());

        Matcher m = SPEC.matcher(origen);
        boolean tieneFormato = false;
        while (m.find()) {
            if (!"%".equals(m.group(2))) {
                tieneFormato = true;
                break;
            }
        }
        if (tieneFormato) {
            Patron p = conFormato.add(origen) ? Patron.crear(origen, trad) : null;
            if (p != null)
                patrones.add(p);
            return;
        }

        String o = origen.replace("%%", "%");
        String t = trad.replace("%%", "%");
        // Un texto exacto manda sobre el recorte de otro: "Select" sobre "Select ".
        if (!exactos.containsKey(o) || recortados.remove(o))
            exactos.put(o, t);
        String ot = o.trim();
        if (!ot.equals(o) && !ot.isEmpty() && !exactos.containsKey(ot)) {
            exactos.put(ot, t.trim());
            recortados.add(ot);
        }

        // "Exported " suele ir seguido de un nombre: "Exported mapa.kmz".
        boolean suelto = ot.indexOf(' ') < 0 && Character.isLetterOrDigit(ot.isEmpty() ? ' ' : ot.charAt(ot.length() - 1));
        if (o.endsWith(" ") && ot.length() >= 4 && (!suelto || PREFIJOS_SUELTOS.contains(ot))) {
            Patron p = !conFormato.add(o + "%s") ? null : Patron.crear(o + "%s", t.endsWith(" ") ? t + "%s" : t + " %s");
            if (p != null)
                patrones.add(p);
        }
    }

    /** Devuelve la traducción de un texto visible, o null si no hay. */
    String traducir(String s) {
        if (s == null || s.isEmpty())
            return null;
        String t = exactos.get(s);
        // Una traducción nuestra puede coincidir con un texto de ATAK: "Red" es el color
        // en inglés y también Network en español. Si viene del inglés, se traduce.
        if (salidas.contains(s) && (t == null || locales.contains(s)))
            return null;
        if (t != null)
            return t;

        String c = cache.get(s);
        if (c != null)
            return c == SIN_TRADUCCION ? null : c;

        String r = null;
        String st = s.trim();
        if (!st.equals(s) && !st.isEmpty()) {
            String tt = exactos.get(st);
            if (tt != null) {
                int ini = s.indexOf(st);
                r = s.substring(0, ini) + tt + s.substring(ini + st.length());
            }
        }
        if (r == null)
            r = conPatrones(s);
        // "9.1 MB cached ": los espacios de los extremos se conservan.
        if (r == null && !st.equals(s) && !st.isEmpty()) {
            String tt = conPatrones(st);
            if (tt != null) {
                int ini = s.indexOf(st);
                r = s.substring(0, ini) + tt + s.substring(ini + st.length());
            }
        }
        if (r == null && s.indexOf('/') > 0)
            r = ruta(s);
        cache.put(s, r == null ? SIN_TRADUCCION : r);
        return r;
    }

    private String conPatrones(String s) {
        for (Patron p : patrones) {
            String r = p.aplicar(s, this);
            if (r != null)
                return r;
        }
        return null;
    }

    /**
     * Rutas de menús como "Settings/My Preferences": se traducen por trozos,
     * pero solo si todos los trozos son textos conocidos.
     */
    private String ruta(String s) {
        String[] partes = s.split("/", -1);
        if (partes.length < 2)
            return null;
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < partes.length; i++) {
            String p = partes[i];
            String t = exactos.get(p);
            if (t == null && salidas.contains(p))
                t = p;
            if (t == null)
                return null;
            if (i > 0)
                sb.append('/');
            sb.append(t);
        }
        return sb.toString();
    }

    private static String leer(InputStream in) throws Exception {
        try {
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            byte[] buf = new byte[16384];
            int n;
            while ((n = in.read(buf)) > 0)
                out.write(buf, 0, n);
            return new String(out.toByteArray(), StandardCharsets.UTF_8);
        } finally {
            in.close();
        }
    }

    /** Texto con huecos (%s, %d…) convertido en expresión regular. */
    static final class Patron {
        final Pattern regex;
        final String pista;      // trozo fijo más largo, para descartar rápido
        final int literal;       // caracteres fijos en total
        final int[] grupoDeArg;  // índice de argumento (1..n) -> grupo de la regex
        final String plantilla;  // traducción con sus especificadores

        private Patron(Pattern regex, String pista, int literal, int[] grupoDeArg, String plantilla) {
            this.regex = regex;
            this.pista = pista;
            this.literal = literal;
            this.grupoDeArg = grupoDeArg;
            this.plantilla = plantilla;
        }

        static Patron crear(String origen, String trad) {
            StringBuilder re = new StringBuilder("^");
            Matcher m = SPEC.matcher(origen);
            int pos = 0, siguiente = 0, grupo = 0, literal = 0;
            String pista = "";
            Map<Integer, Integer> args = new HashMap<>();
            while (m.find()) {
                String fijo = origen.substring(pos, m.start());
                literal += fijo.length();
                if (fijo.length() > pista.length())
                    pista = fijo;
                re.append(Pattern.quote(fijo));
                if ("%".equals(m.group(2))) {
                    re.append('%');
                    literal++;
                } else {
                    int arg = m.group(1) != null ? Integer.parseInt(m.group(1)) : ++siguiente;
                    // %d y %f solo aceptan números: "%d Items" no debe atrapar "Mis Items".
                    char tipo = m.group(2).charAt(0);
                    if (tipo == 'd')
                        re.append("(-?\\d+)");
                    else if (tipo == 'f')
                        re.append("(-?[\\d.,]+)");
                    else
                        re.append("(.+?)");
                    args.put(arg, ++grupo);
                }
                pos = m.end();
            }
            String fijo = origen.substring(pos);
            literal += fijo.length();
            if (fijo.length() > pista.length())
                pista = fijo;
            re.append(Pattern.quote(fijo)).append('$');

            // Un patrón casi sin texto fijo ("%s", "%1$s %2$s") lo atraparía todo.
            if (literal < 3 || pista.trim().length() < 2)
                return null;
            int max = 0;
            for (int k : args.keySet())
                max = Math.max(max, k);
            int[] grupoDeArg = new int[max + 1];
            for (Map.Entry<Integer, Integer> e : args.entrySet())
                grupoDeArg[e.getKey()] = e.getValue();
            return new Patron(Pattern.compile(re.toString(), Pattern.DOTALL),
                    pista, literal, grupoDeArg, trad);
        }

        String aplicar(String s, Diccionario dic) {
            if (!s.contains(pista))
                return null;
            Matcher mm = regex.matcher(s);
            if (!mm.matches())
                return null;
            StringBuilder out = new StringBuilder();
            Matcher m = SPEC.matcher(plantilla);
            int pos = 0, siguiente = 0;
            while (m.find()) {
                out.append(plantilla, pos, m.start());
                if ("%".equals(m.group(2))) {
                    out.append('%');
                } else {
                    int arg = m.group(1) != null ? Integer.parseInt(m.group(1)) : ++siguiente;
                    String valor = "";
                    if (arg < grupoDeArg.length && grupoDeArg[arg] > 0)
                        valor = mm.group(grupoDeArg[arg]);
                    // Un hueco puede contener a su vez un texto de ATAK ("Delete %s?")
                    // o algo que encaje en otro patrón ("Last Updated: 2h 2m ago").
                    // Siempre es más corto que s, así que la recursión termina.
                    String v = dic.exactos.get(valor);
                    if (v == null && valor.length() < s.length())
                        v = dic.conPatrones(valor);
                    out.append(v != null ? v : valor);
                }
                pos = m.end();
            }
            out.append(plantilla.substring(pos));
            return out.toString();
        }
    }
}
