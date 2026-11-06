package com.merlinkitsune.starengine.geckolib.loading.math.function.generic;

import net.minecraft.util.Mth;
import org.jspecify.annotations.Nullable;
import com.merlinkitsune.starengine.geckolib.animation.state.ControllerState;
import com.merlinkitsune.starengine.geckolib.loading.math.MathValue;
import com.merlinkitsune.starengine.geckolib.loading.math.function.MathFunction;

/// [MathFunction] value supplier
///
/// **Contract:**
///
/// Returns the sine of the input value angle, with the input angle converted to radians
public final class SinFunction extends MathFunction {
    private final MathValue value;

    public SinFunction(MathValue... values) {
        super(values);

        this.value = values[0];
    }

    @Override
    public String getName() {
        return "math.sin";
    }

    @Override
    public double compute(@Nullable ControllerState controllerState) {
        return Math.sin(this.value.get(controllerState) * Mth.DEG_TO_RAD);
    }

    @Override
    public int getMinArgs() {
        return 1;
    }

    @Override
    public MathValue[] getArgs() {
        return new MathValue[] {this.value};
    }
}
