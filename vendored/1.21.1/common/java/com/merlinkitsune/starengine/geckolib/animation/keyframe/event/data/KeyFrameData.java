/*
 * Copyright (c) 2020.
 * Author: Bernie G. (Gecko)
 */

package com.merlinkitsune.starengine.geckolib.animation.keyframe.event.data;

import com.merlinkitsune.starengine.geckolib.animation.keyframe.Keyframe;

import java.util.Objects;

/**
 * Base class for custom {@link Keyframe} events
 *
 * @see ParticleKeyframeData
 * @see SoundKeyframeData
 */
public abstract class KeyFrameData {
	private final double startTick;

	public KeyFrameData(double startTick) {
		this.startTick = startTick;
	}

	/**
	 * Gets the start tick of the keyframe instruction
	 */
	public double getStartTick() {
		return this.startTick;
	}

	@Override
	public boolean equals(Object obj) {
		if (this == obj)
			return true;

		if (!(obj instanceof KeyFrameData other))
			return false;

		return this.startTick == other.startTick;
	}

	@Override
	public int hashCode() {
		return Objects.hashCode(this.startTick);
	}
}
