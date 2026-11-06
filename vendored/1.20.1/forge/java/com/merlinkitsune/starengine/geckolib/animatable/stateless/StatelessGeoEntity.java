package com.merlinkitsune.starengine.geckolib.animatable.stateless;

import net.minecraft.world.entity.Entity;
import net.minecraftforge.network.PacketDistributor;
import com.merlinkitsune.starengine.geckolib.animatable.GeoEntity;
import com.merlinkitsune.starengine.geckolib.core.animation.RawAnimation;
import com.merlinkitsune.starengine.geckolib.network.GeckoLibNetwork;
import com.merlinkitsune.starengine.geckolib.network.packet.StatelessEntityPlayAnimPacket;
import com.merlinkitsune.starengine.geckolib.network.packet.StatelessEntityStopAnimPacket;

/**
 * Extension of {@link StatelessAnimatable} for {@link GeoEntity} animatables
 */
public non-sealed interface StatelessGeoEntity extends StatelessAnimatable, GeoEntity {
    /**
     * Start or continue a pre-defined animation
     */
    @Override
    default void playAnimation(RawAnimation animation) {
        if (!(this instanceof Entity self))
            throw new ClassCastException("Cannot use StatelessGeoEntity on a non-entity animatable!");

        if (self.level().isClientSide) {
            handleClientAnimationPlay(this, self.getId(), animation);
        }
        else {
            GeckoLibNetwork.send(new StatelessEntityPlayAnimPacket(self.getId(), false, animation), PacketDistributor.TRACKING_ENTITY_AND_SELF.with(() -> self));
        }
    }

    /**
     * Stop an already-playing animation
     */
    @Override
    default void stopAnimation(String animation) {
        if (!(this instanceof Entity self))
            throw new ClassCastException("Cannot use StatelessGeoEntity on a non-entity animatable!");

        if (self.level().isClientSide) {
            handleClientAnimationStop(this, self.getId(), animation);
        }
        else {
            GeckoLibNetwork.send(new StatelessEntityStopAnimPacket(self.getId(), false, animation), PacketDistributor.TRACKING_ENTITY_AND_SELF.with(() -> self));
        }
    }
}
