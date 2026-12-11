package knozy.packagedexactinputs;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Properties;
import java.util.Set;

import org.objectweb.asm.tree.ClassNode;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.spongepowered.asm.mixin.extensibility.IMixinConfigPlugin;
import org.spongepowered.asm.mixin.extensibility.IMixinInfo;

import net.neoforged.fml.loading.FMLPaths;
import net.neoforged.fml.loading.LoadingModList;

/**
 * Skips the AE2 mixins when AE2 is not installed, and the AE All Pattern ones without that mod.
 *
 * Also skips the mixins on AE2's own pattern classes when config/packagedexactinputs.properties
 * says ae2OwnPatterns=false, so the mod then only acts on PackagedAuto patterns. Mixins are applied
 * before the mod loader's config system loads, so that switch is a plain file read here and needs a restart.
 */
public class MixinPlugin implements IMixinConfigPlugin {

	private static final Logger LOGGER = LoggerFactory.getLogger("PackagedExactInputs");
	private static final String CONFIG_FILE = PackagedExactInputs.MOD_ID + ".properties";
	private static final String AE2_OWN_PATTERNS = "ae2OwnPatterns";

	/** The mixins that change AE2's own processing, crafting and smithing patterns. */
	private static final Set<String> AE2_OWN_PATTERN_MIXINS = Set.of(
			"AEProcessingInputMixin", "AEProcessingPatternMixin",
			"AECraftingInputMixin", "AECraftingPatternMixin",
			"AESmithingInputMixin", "AESmithingPatternMixin");

	private boolean ae2OwnPatterns = true;

	@Override
	public void onLoad(String mixinPackage) {
		ae2OwnPatterns = readAe2OwnPatterns();
		if(!ae2OwnPatterns) {
			LOGGER.info("{}=false: leaving AE2's own patterns untouched, only PackagedAuto patterns are changed", AE2_OWN_PATTERNS);
		}
	}

	@Override
	public boolean shouldApplyMixin(String targetClassName, String mixinClassName) {
		if(mixinClassName.contains(".mixin.appeng.")) {
			if(!ae2OwnPatterns && AE2_OWN_PATTERN_MIXINS.contains(mixinClassName.substring(mixinClassName.lastIndexOf('.') + 1))) {
				return false;
			}
			return isLoaded("ae2");
		}
		if(mixinClassName.contains(".mixin.aeallpattern.")) {
			return isLoaded("ae2") && isLoaded("aeallpattern");
		}
		return true;
	}

	private static boolean isLoaded(String modId) {
		return LoadingModList.get().getModFileById(modId) != null;
	}

	/** Reads the switch, writing the file with the default when it is missing. A broken file keeps the default. */
	private static boolean readAe2OwnPatterns() {
		Path file = FMLPaths.CONFIGDIR.get().resolve(CONFIG_FILE);
		Properties props = new Properties();
		if(Files.exists(file)) {
			try(Reader reader = Files.newBufferedReader(file, StandardCharsets.UTF_8)) {
				props.load(reader);
			}
			catch(IOException | IllegalArgumentException e) {
				LOGGER.warn("Could not read {}, using {}=true", file, AE2_OWN_PATTERNS, e);
				return true;
			}
		}
		String value = props.getProperty(AE2_OWN_PATTERNS);
		if(value == null) {
			writeDefault(file);
			return true;
		}
		return !value.trim().equalsIgnoreCase("false");
	}

	private static void writeDefault(Path file) {
		try {
			Files.createDirectories(file.getParent());
			try(Writer writer = Files.newBufferedWriter(file, StandardCharsets.UTF_8)) {
				writer.write("# Packaged Exact Inputs. Changes take effect after a restart.\n");
				writer.write("#\n");
				writer.write("# true:  AE2's own processing, crafting and smithing patterns in a Pattern Provider\n");
				writer.write("#        also accept stored items with extra data (the weak-components rule).\n");
				writer.write("# false: AE2's own patterns stay exact; only PackagedAuto patterns are changed.\n");
				writer.write(AE2_OWN_PATTERNS + "=true\n");
			}
		}
		catch(IOException e) {
			LOGGER.warn("Could not write {}", file, e);
		}
	}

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

	@Override
	public void postApply(String targetClassName, ClassNode targetClass, String mixinClassName, IMixinInfo mixinInfo) {}
}
