package com.merlinkitsune.starengine.geckolib.event.object;

import net.neoforged.bus.api.Event;
import com.merlinkitsune.starengine.geckolib.animatable.GeoAnimatable;
import com.merlinkitsune.starengine.geckolib.event.GeoRenderEvent;
import com.merlinkitsune.starengine.geckolib.renderer.GeoObjectRenderer;
import com.merlinkitsune.starengine.geckolib.renderer.base.GeoRenderState;

/// One-time event for a [GeoObjectRenderer] called on first initialisation
///
/// Use this event to add render layers to the renderer as needed
///
/// **<u>NOTE:</u>** Some methods on this event are not overridden in this class. Check [GeoRenderEvent]
///
/// @see GeoRenderEvent
/// @see CompileRenderLayers
public class CompileObjectRenderLayersEvent<T extends GeoAnimatable, E, R extends GeoRenderState> extends Event implements GeoRenderEvent.Object.CompileRenderLayers<T, E, R> {
    private final GeoObjectRenderer<T, E, R> renderer;

    public CompileObjectRenderLayersEvent(GeoObjectRenderer<T, E, R> renderer) {
        this.renderer = renderer;
    }

    @Override
    public GeoObjectRenderer<T, E, R> getRenderer() {
        return this.renderer;
    }
}
