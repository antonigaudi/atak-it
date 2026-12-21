package it.atakit.plugin;

import android.content.Context;

import com.atak.plugins.impl.AbstractPluginLifecycle;

/** Punto de entrada que ATAK carga desde assets/plugin.xml. */
public class ItalianoLifecycle extends AbstractPluginLifecycle {

    public ItalianoLifecycle(Context ctx) {
        super(ctx, new ItalianoMapComponent());
    }
}
