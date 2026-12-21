package it.atakit.plugin;

import android.content.Context;
import android.content.Intent;

import com.atakmap.android.maps.AbstractMapComponent;
import com.atakmap.android.maps.MapView;
import com.atakmap.coremap.log.Log;

/** Carga el diccionario y arranca el traductor de la interfaz. */
public class ItalianoMapComponent extends AbstractMapComponent {

    private static final String TAG = "ATAK-IT";

    private Traductor traductor;

    @Override
    public void onCreate(Context pluginContext, Intent intent, MapView view) {
        try {
            Diccionario dic = Diccionario.cargar(pluginContext, view.getContext());
            traductor = new Traductor(dic);
            traductor.iniciar();
            Log.i(TAG, "traductor iniciado: " + dic.resumen());
        } catch (Exception e) {
            Log.e(TAG, "no se pudo iniciar el traductor", e);
        }
    }

    @Override
    protected void onDestroyImpl(Context context, MapView view) {
        if (traductor != null)
            traductor.detener();
    }
}
