package com.merlinkitsune.starengine.geckolib.loading.math.function.misc;

import org.jspecify.annotations.Nullable;
import com.merlinkitsune.starengine.geckolib.animation.state.ControllerState;
import com.merlinkitsune.starengine.geckolib.loading.math.MathValue;
import com.merlinkitsune.starengine.geckolib.loading.math.function.MathFunction;
import com.merlinkitsune.starengine.geckolib.loading.math.value.Constant;

/// [MathFunction] value supplier
///
/// **Contract:**
///
/// Returns <a href="https://en.wikipedia.org/wiki/Pi">PI</a>
public final class PiFunction extends MathFunction {
    public PiFunction(MathValue... values) {
        super(values);
    }

    @Override
    public String getName() {
        return "math.pi";
    }

    @Override
    public double compute(@Nullable ControllerState controllerState) {
        return Math.PI;
    }

    @Override
    public boolean isMutable(MathValue... values) {
        return false;
    }

    @Override
    public int getMinArgs() {
        return 0;
    }

    @Override
    public MathValue[] getArgs() {
        return new MathValue[] {new Constant(Math.PI)};
    }
}
