package com.merlinkitsune.starengine.geckolib.event.armor;

import net.minecraft.client.renderer.entity.state.HumanoidRenderState;
import net.minecraft.world.item.Item;
import net.neoforged.bus.api.Event;
import com.merlinkitsune.starengine.geckolib.animatable.GeoItem;
import com.merlinkitsune.starengine.geckolib.event.GeoRenderEvent;
import com.merlinkitsune.starengine.geckolib.renderer.GeoArmorRenderer;
import com.merlinkitsune.starengine.geckolib.renderer.GeoBlockRenderer;
import com.merlinkitsune.starengine.geckolib.renderer.base.GeoRenderState;

/// One-time event for a [GeoBlockRenderer] called on first initialisation
///
/// Use this event to add render layers to the renderer as needed
///
/// **<u>NOTE:</u>** Some methods on this event are not overridden in this class. Check [GeoRenderEvent]
///
/// @see GeoRenderEvent
/// @see CompileRenderLayers
public class CompileArmorRenderLayersEvent<T extends Item & GeoItem, R extends HumanoidRenderState & GeoRenderState> extends Event implements GeoRenderEvent.Armor.CompileRenderLayers<T, R> {
    private final GeoArmorRenderer<T, R> renderer;

    public CompileArmorRenderLayersEvent(GeoArmorRenderer<T, R> renderer) {
        this.renderer = renderer;
    }

    @Override
    public GeoArmorRenderer<T, R> getRenderer() {
        return this.renderer;
    }
}
