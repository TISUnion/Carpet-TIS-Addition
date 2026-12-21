/*
 * This file is part of the Carpet TIS Addition project, licensed under the
 * GNU Lesser General Public License v3.0
 *
 * Copyright (C) 2023  Fallen_Breath and contributors
 *
 * Carpet TIS Addition is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Lesser General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * Carpet TIS Addition is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU Lesser General Public License for more details.
 *
 * You should have received a copy of the GNU Lesser General Public License
 * along with Carpet TIS Addition.  If not, see <https://www.gnu.org/licenses/>.
 */

package carpettisaddition;

import carpet.CarpetExtension;
import carpet.CarpetServer;
import carpettisaddition.commands.CommandTreeContext;
import carpettisaddition.commands.lifetime.LifeTimeCommand;
import carpettisaddition.commands.lifetime.LifeTimeTracker;
import carpettisaddition.commands.manipulate.ManipulateCommand;
import carpettisaddition.commands.possession.PossessionCommand;
import carpettisaddition.commands.possession.PossessionManager;
import carpettisaddition.commands.raid.RaidCommand;
import carpettisaddition.commands.raid.RaidTracker;
import carpettisaddition.commands.raycast.RaycastCommand;
import carpettisaddition.commands.refresh.RefreshCommand;
import carpettisaddition.commands.removeentity.RemoveEntityCommand;
import carpettisaddition.commands.scounter.SupplierCounterCommand;
import carpettisaddition.commands.sleep.SleepCommand;
import carpettisaddition.commands.speedtest.SpeedTestCommand;
import carpettisaddition.commands.stop.StopCommandDoubleConfirmation;
import carpettisaddition.commands.xcounter.XpCounterCommand;
import carpettisaddition.helpers.rule.instantBlockUpdaterReintroduced.InstantBlockUpdaterChanger;
import carpettisaddition.helpers.rule.lightEngineMaxBatchSize.LightBatchSizeChanger;
import carpettisaddition.helpers.rule.yeetUpdateSuppressionCrash.UpdateSuppressionYeeter;
import carpettisaddition.logging.TISAdditionLoggerRegistry;
import carpettisaddition.logging.loggers.entityIdCounter.EntityIdCounterHUDLogger;
import carpettisaddition.logging.loggers.lightqueue.LightQueueHUDLogger;
import carpettisaddition.logging.loggers.microtiming.MicroTimingLoggerManager;
import carpettisaddition.logging.loggers.microtiming.marker.MicroTimingMarkerManager;
import carpettisaddition.logging.loggers.microtiming.utils.MicroTimingStandardCarpetLogger;
import carpettisaddition.logging.loggers.mobcapsLocal.MobcapsLocalLogger;
import carpettisaddition.logging.loggers.phantom.PhantomLogger;
import carpettisaddition.network.TISCMServerPacketHandler;
import carpettisaddition.settings.CarpetRuleRegistrar;
import carpettisaddition.translations.TISAdditionTranslations;
import carpettisaddition.translations.TranslationConstants;
import carpettisaddition.utils.PlayerUtils;
import carpettisaddition.utils.deobfuscator.StackTraceDeobfuscator;
import com.google.common.collect.Lists;
import com.google.common.collect.Maps;
import com.mojang.brigadier.CommandDispatcher;
import net.minecraft.server.MinecraftServer;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.server.level.ServerPlayer;

import java.util.Map;

//#if MC >= 11900
//$$ import net.minecraft.commands.CommandBuildContext;
//#endif

//#if MC >= 1.18.2
//$$ import com.mojang.logging.LogUtils;
//$$ import org.slf4j.Logger;
//#else
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
//#endif

//#if MC >= 11600
//$$ import carpet.script.annotation.AnnotationParser;
//$$ import carpettisaddition.script.Functions;
//$$ import carpettisaddition.script.MicroTimingEvent;
//#endif

public class CarpetTISAdditionServer implements CarpetExtension
{
	public static final Logger LOGGER =
			//#if MC >= 11802
			//$$ LogUtils.getLogger();
			//#else
			LogManager.getLogger();
			//#endif

	private static final CarpetTISAdditionServer INSTANCE = new CarpetTISAdditionServer();
	public static final String compactName = CarpetTISAdditionMod.COMPACT_NAME;
	public static MinecraftServer minecraft_server;

	@Override
	public String version()
	{
		return CarpetTISAdditionMod.MOD_ID;
	}

	public static CarpetTISAdditionServer getInstance()
	{
		return INSTANCE;
	}

	public static void init()
	{
		CarpetServer.manageExtension(INSTANCE);
		TISAdditionTranslations.loadTranslations();

		UpdateSuppressionYeeter.noop();
		StopCommandDoubleConfirmation.noop();
	}

	@Override
	public void onGameStarted()
	{
		StackTraceDeobfuscator.fetchMapping();

		// rule description & extras depend on translation
		CarpetRuleRegistrar.register(CarpetServer.settingsManager, CarpetTISAdditionSettings.class);

		// Let's do some logging things
		//#if MC < 11500
		//$$ TISAdditionLoggerRegistry.registerLoggers();
		//#endif

		// scarpet things
		//#if MC >= 11600
		//$$ AnnotationParser.parseFunctionClass(Functions.class);
		//$$ MicroTimingEvent.noop();  //to register event properly
		//#endif
	}

	@Override
	public void onServerLoaded(MinecraftServer server)
	{
		minecraft_server = server;
		CarpetTISAdditionSettings.onWorldLoadingStarted();
	}

	/**
	 * Carpet has issue (bug) to call onServerLoadedWorlds in IntegratedServer, so just do it myself to make sure it works properly
	 * Only in <= 1.15.x
	 * In MC 1.16+ it doesn't need to inject into IntegratedServer class, but we keep our onServerLoadedWorlds hook for easier compat
	 */
	public void onServerLoadedWorlds$TISCM(MinecraftServer server)
	{
		MicroTimingLoggerManager.attachServer(server);
		MicroTimingMarkerManager.getInstance().clear();
		InstantBlockUpdaterChanger.apply();
		LifeTimeTracker.attachServer(server);
		LightBatchSizeChanger.apply();
		LightQueueHUDLogger.getInstance().attachServer(server);
	}

	@Override
	public void onServerClosed(MinecraftServer server)
	{
		LifeTimeTracker.detachServer();
		MicroTimingLoggerManager.detachServer();
		MobcapsLocalLogger.getInstance().onServerClosed();
		PossessionManager.getInstance().onServerClosed(server);
		RaidTracker.getInstance().stop();
		SpeedTestCommand.getInstance().onServerClosed();
		TISCMServerPacketHandler.getInstance().onServerClosed();
	}

	@Override
	public void onTick(MinecraftServer server)
	{
		EntityIdCounterHUDLogger.getInstance().tick();
		LightQueueHUDLogger.getInstance().tick();
		MicroTimingMarkerManager.getInstance().tick();
		PhantomLogger.getInstance().tick();
		PossessionManager.getInstance().tick(server);
	}

	public void onCarpetClientHello(ServerPlayer player)
	{
		PlayerUtils.getServerFromPlayer(player).execute(() -> MicroTimingStandardCarpetLogger.getInstance().onCarpetClientHello(player));
	}

	@Override
	public void registerCommands(
			CommandDispatcher<CommandSourceStack> dispatcher
			//#if MC >= 11900
			//$$ , CommandBuildContext commandBuildContext
			//#endif
	)
	{
		CommandTreeContext.Register context = CommandTreeContext.of(
				dispatcher
				//#if MC >= 11900
				//$$ , commandBuildContext
				//#endif
		);
		Lists.newArrayList(
				LifeTimeCommand.getInstance(),
				ManipulateCommand.getInstance(),
				PossessionCommand.getInstance(),
				RefreshCommand.getInstance(),
				RaidCommand.getInstance(),
				RaycastCommand.getInstance(),
				RemoveEntityCommand.getInstance(),
				SleepCommand.getInstance(),
				SpeedTestCommand.getInstance(),
				SupplierCounterCommand.getInstance(),
				XpCounterCommand.getInstance()
		).forEach(command ->
				command.registerCommand(context)
		);
	}

	@Override
	public void onPlayerLoggedOut(ServerPlayer player)
	{
		MicroTimingMarkerManager.getInstance().onPlayerDisconnected(player.connection);
		TISCMServerPacketHandler.getInstance().onPlayerDisconnected(player.connection);
		SpeedTestCommand.getInstance().onPlayerDisconnected(player);
	}

	//#if MC >= 11500
	@Override
	public void registerLoggers()
	{
		TISAdditionLoggerRegistry.registerLoggers();
	}

	@Override
	public Map<String, String> canHasTranslations(String lang)
	{
		Map<String, String> trimmedTranslation = Maps.newHashMap();
		String prefix = TranslationConstants.CARPET_TRANSLATIONS_KEY_PREFIX;
		TISAdditionTranslations.getTranslations(lang).forEach((key, value) -> {
			if (key.startsWith(prefix))
			{
				String newKey = key.substring(prefix.length());
				//#if MC >= 11901
				//$$ newKey = "carpet." + newKey;
				//#endif
				trimmedTranslation.put(newKey, value);
			}
		});
		return trimmedTranslation;
	}
	//#endif
}
