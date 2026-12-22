package it.atakit.plugin;

import android.os.Handler;
import android.os.Looper;
import android.view.View;
import android.view.ViewGroup;
import android.view.ViewTreeObserver;
import android.widget.EditText;
import android.widget.TextView;

import com.atakmap.coremap.log.Log;

import java.lang.ref.WeakReference;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;

/**
 * Recorre las ventanas de ATAK (actividad, diálogos, menús emergentes) y cambia
 * cada texto que tenga traducción.
 *
 * Cada ventana se traduce al terminar su layout, antes de dibujarse, para que no
 * se vea el texto en inglés. Como algunos textos cambian sin provocar un layout,
 * además se repasa todo cada medio segundo.
 */
final class Traductor {

    private static final String TAG = "ATAK-IT";
    private static final long PERIODO_MS = 500;

    private final Diccionario dic;
    private final Handler handler = new Handler(Looper.getMainLooper());
    private final Map<View, ViewTreeObserver.OnGlobalLayoutListener> raices = new WeakHashMap<>();
    /** Último texto que pusimos en cada vista, para no traducir dos veces. */
    private final Map<TextView, String> puestos = new WeakHashMap<>();
    private final Map<TextView, String> puestosHint = new WeakHashMap<>();

    private Object wmGlobal;
    private Field campoVistas;
    private boolean activo;
    private boolean falloAvisado;

    private final Runnable repaso = new Runnable() {
        @Override
        public void run() {
            if (!activo)
                return;
            try {
                for (View raiz : buscarRaices()) {
                    enganchar(raiz);
                    if (raiz.isShown())
                        recorrer(raiz);
                }
            } catch (Throwable t) {
                Log.w(TAG, "fallo en el repaso", t);
            }
            handler.postDelayed(this, PERIODO_MS);
        }
    };

    Traductor(Diccionario dic) {
        this.dic = dic;
    }

    void iniciar() {
        try {
            Class<?> c = Class.forName("android.view.WindowManagerGlobal");
            Method get = c.getMethod("getInstance");
            wmGlobal = get.invoke(null);
            campoVistas = c.getDeclaredField("mViews");
            campoVistas.setAccessible(true);
        } catch (Throwable t) {
            Log.w(TAG, "sin acceso a WindowManagerGlobal; solo se traducirá la ventana principal", t);
            wmGlobal = null;
        }
        activo = true;
        handler.post(repaso);
    }

    void detener() {
        activo = false;
        handler.removeCallbacks(repaso);
        for (Map.Entry<View, ViewTreeObserver.OnGlobalLayoutListener> e : raices.entrySet()) {
            ViewTreeObserver vto = e.getKey().getViewTreeObserver();
            if (vto.isAlive())
                vto.removeOnGlobalLayoutListener(e.getValue());
        }
        raices.clear();
        puestos.clear();
        puestosHint.clear();
    }

    /** Raíces de todas las ventanas de la aplicación. */
    private List<View> buscarRaices() {
        List<View> lista = new ArrayList<>();
        if (wmGlobal != null) {
            try {
                Object v = campoVistas.get(wmGlobal);
                if (v instanceof List) {
                    synchronized (wmGlobal) {
                        for (Object o : (List<?>) v)
                            if (o instanceof View)
                                lista.add((View) o);
                    }
                }
            } catch (Throwable t) {
                // Puede ser puntual (la lista cambia mientras se lee): se reintenta
                // en el siguiente repaso y solo se avisa una vez.
                if (!falloAvisado)
                    Log.w(TAG, "no se pudieron leer las ventanas", t);
                falloAvisado = true;
            }
        }
        if (lista.isEmpty()) {
            View mapa = com.atakmap.android.maps.MapView.getMapView();
            if (mapa != null)
                lista.add(mapa.getRootView());
        }
        return lista;
    }

    private void enganchar(final View raiz) {
        if (raices.containsKey(raiz))
            return;
        // Referencia débil: el listener es un valor de "raices" y, si retuviera la
        // vista, su clave no se liberaría nunca.
        final WeakReference<View> ref = new WeakReference<>(raiz);
        ViewTreeObserver.OnGlobalLayoutListener l = () -> {
            View v = ref.get();
            if (activo && v != null)
                recorrer(v);
        };
        raiz.getViewTreeObserver().addOnGlobalLayoutListener(l);
        raices.put(raiz, l);
    }

    private void recorrer(View v) {
        if (v.getVisibility() != View.VISIBLE)
            return;
        if (v instanceof TextView)
            traducir((TextView) v);
        if (v instanceof ViewGroup) {
            ViewGroup g = (ViewGroup) v;
            for (int i = 0, n = g.getChildCount(); i < n; i++) {
                View hijo = g.getChildAt(i);
                if (hijo != null)
                    recorrer(hijo);
            }
        }
    }

    private void traducir(TextView tv) {
        CharSequence hint = tv.getHint();
        if (hint != null && hint.length() > 0) {
            String h = hint.toString();
            String t = h.equals(puestosHint.get(tv)) ? null : dic.traducir(h);
            if (t != null && !t.equals(h)) {
                puestosHint.put(tv, t);
                tv.setHint(t);
            }
        }
        // Lo que escribe el usuario no se toca.
        if (tv instanceof EditText)
            return;
        CharSequence cs = tv.getText();
        if (cs == null || cs.length() == 0)
            return;
        String s = cs.toString();
        if (s.equals(puestos.get(tv)))
            return;
        String t = dic.traducir(s);
        if (t != null && !t.equals(s)) {
            puestos.put(tv, t);
            tv.setText(t);
        }
    }
}
