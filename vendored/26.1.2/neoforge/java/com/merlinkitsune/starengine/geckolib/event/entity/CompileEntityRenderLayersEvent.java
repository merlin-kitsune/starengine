package com.merlinkitsune.starengine.geckolib.event.entity;

import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.world.entity.Entity;
import net.neoforged.bus.api.Event;
import com.merlinkitsune.starengine.geckolib.animatable.GeoAnimatable;
import com.merlinkitsune.starengine.geckolib.event.GeoRenderEvent;
import com.merlinkitsune.starengine.geckolib.renderer.GeoEntityRenderer;
import com.merlinkitsune.starengine.geckolib.renderer.base.GeoRenderState;

/// One-time event for a [GeoEntityRenderer] called on first initialisation
///
/// Use this event to add render layers to the renderer as needed
///
/// **<u>NOTE:</u>** Some methods on this event are not overridden in this class. Check [GeoRenderEvent]
///
/// @see GeoRenderEvent
/// @see CompileRenderLayers
public class CompileEntityRenderLayersEvent<T extends Entity & GeoAnimatable, R extends EntityRenderState & GeoRenderState> extends Event implements GeoRenderEvent.Entity.CompileRenderLayers<T, R> {
    private final GeoEntityRenderer<T, R> renderer;

    public CompileEntityRenderLayersEvent(GeoEntityRenderer<T, R> renderer) {
        this.renderer = renderer;
    }

    @Override
    public GeoEntityRenderer<T, R> getRenderer() {
        return this.renderer;
    }
}
