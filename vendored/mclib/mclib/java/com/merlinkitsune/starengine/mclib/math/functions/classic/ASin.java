package com.merlinkitsune.starengine.mclib.math.functions.classic;

import com.merlinkitsune.starengine.mclib.math.IValue;
import com.merlinkitsune.starengine.mclib.math.functions.Function;

public class ASin extends Function {
   public ASin(IValue[] values, String name) throws Exception {
      super(values, name);
   }

   @Override
   public int getRequiredArguments() {
      return 1;
   }

   @Override
   public double get() {
      return Math.asin(this.getArg(0));
   }
}
