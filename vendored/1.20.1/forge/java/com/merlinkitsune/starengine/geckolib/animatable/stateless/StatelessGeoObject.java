package com.merlinkitsune.starengine.geckolib.animatable.stateless;

import com.merlinkitsune.starengine.geckolib.core.animatable.GeoAnimatable;
import com.merlinkitsune.starengine.geckolib.core.animation.RawAnimation;

/**
 * Extension of {@link StatelessAnimatable} for custom {@link GeoAnimatable}s
 * <p>
 * Implementation of {@link StatelessAnimatable#playAnimation(RawAnimation)} and {@link StatelessAnimatable#stopAnimation(String)} is left up
 * to the implementers of this interface, as well as any additional handling required
 */
public non-sealed interface StatelessGeoObject extends StatelessAnimatable, GeoAnimatable {}
