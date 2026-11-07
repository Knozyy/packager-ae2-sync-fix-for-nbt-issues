package thelm.packagedexactinputs;

import java.util.List;
import java.util.Set;

import org.objectweb.asm.tree.ClassNode;
import org.spongepowered.asm.mixin.extensibility.IMixinConfigPlugin;
import org.spongepowered.asm.mixin.extensibility.IMixinInfo;

import net.minecraftforge.fml.loading.LoadingModList;

/** Skips the AE2 mixins when AE2 is not installed, and the AE All Pattern ones without that mod. */
public class MixinPlugin implements IMixinConfigPlugin {

	@Override
	public boolean shouldApplyMixin(String targetClassName, String mixinClassName) {
		if(mixinClassName.contains(".mixin.appeng.")) {
			return isLoaded("ae2");
		}
		if(mixinClassName.contains(".mixin.aeallpattern.")) {
			boolean apply = isLoaded("ae2") && isLoaded("aeallpattern");
			org.slf4j.LoggerFactory.getLogger("PackagedExactInputs").info("[PackagedExactInputs] {} -> {}: {}",
					mixinClassName, targetClassName, apply ? "applying" : "skipped (aeallpattern not installed)");
			return apply;
		}
		return true;
	}

	private static boolean isLoaded(String modId) {
		return LoadingModList.get().getModFileById(modId) != null;
	}

	@Override
	public void onLoad(String mixinPackage) {}

	@Override
	public String getRefMapperConfig() {
		return null;
	}

	@Override
	public void acceptTargets(Set<String> myTargets, Set<String> otherTargets) {}

	@Override
	public List<String> getMixins() {
		return null;
	}

	@Override
	public void preApply(String targetClassName, ClassNode targetClass, String mixinClassName, IMixinInfo mixinInfo) {}

	/**
	 * The AE All Pattern injectors use require = 0 so a different aeallpattern version cannot crash
	 * the game; say in the log whether each target method really got our call.
	 */
	@Override
	public void postApply(String targetClassName, ClassNode targetClass, String mixinClassName, IMixinInfo mixinInfo) {
		if(!mixinClassName.contains(".mixin.aeallpattern.")) {
			return;
		}
		for(String target : new String[] {"idOnlyTemplates", "tryAttempt"}) {
			boolean found = false;
			for(org.objectweb.asm.tree.MethodNode method : targetClass.methods) {
				if(!method.name.equals(target)) {
					continue;
				}
				for(org.objectweb.asm.tree.AbstractInsnNode insn : method.instructions) {
					if(insn instanceof org.objectweb.asm.tree.MethodInsnNode call && call.name.contains("pei$")) {
						found = true;
					}
				}
			}
			org.slf4j.LoggerFactory.getLogger("PackagedExactInputs").info("[PackagedExactInputs] hook in {}#{}: {}",
					targetClassName, target, found ? "INJECTED" : "NOT injected");
		}
	}
}
