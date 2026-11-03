package thelm.packagedexactinputs.util;

/** Implemented onto the Encoder's per-pattern item handler by a mixin. */
public interface IUseOtherItemsHolder {

	boolean pei$get();

	/** Changes the flag and forces the pattern to be rebuilt so the new value reaches the recipe. */
	void pei$set(boolean value);
}
