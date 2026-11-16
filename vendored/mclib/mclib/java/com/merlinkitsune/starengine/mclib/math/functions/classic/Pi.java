package com.merlinkitsune.starengine.mclib.math.functions.classic;

import com.merlinkitsune.starengine.mclib.math.IValue;
import com.merlinkitsune.starengine.mclib.math.functions.Function;

public class Pi extends Function {
   public Pi(IValue[] values, String name) throws Exception {
      super(values, name);
   }

   @Override
   public double get() {
      return Math.PI;
   }
}
