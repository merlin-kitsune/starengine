package com.merlinkitsune.starengine.geckolib.animatable.stateless;

import com.merlinkitsune.starengine.geckolib.animatable.GeoAnimatable;
import com.merlinkitsune.starengine.geckolib.animation.RawAnimation;

/// Extension of [StatelessAnimatable] for custom [GeoAnimatable]s
///
/// Implementation of [StatelessAnimatable#playAnimation(RawAnimation)] and [StatelessAnimatable#stopAnimation(String)] is left up
/// to the implementers of this interface, as well as any additional handling required
public non-sealed interface StatelessGeoObject extends StatelessAnimatable, GeoAnimatable {}
