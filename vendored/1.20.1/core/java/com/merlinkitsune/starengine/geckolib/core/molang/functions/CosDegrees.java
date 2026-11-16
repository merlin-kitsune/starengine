package com.merlinkitsune.starengine.geckolib.core.molang.functions;

import com.merlinkitsune.starengine.mclib.math.IValue;
import com.merlinkitsune.starengine.mclib.math.functions.Function;

/**
 * Replacement function for {@link com.merlinkitsune.starengine.mclib.math.functions.classic.Cos}, operating in degrees rather than radians.
 */
public class CosDegrees extends Function {
	public CosDegrees(IValue[] values, String name) throws Exception {
		super(values, name);
	}

	@Override
	public int getRequiredArguments() {
		return 1;
	}

	@Override
	public double get() {
		return Math.cos(this.getArg(0) / 180 * Math.PI);
	}
}
