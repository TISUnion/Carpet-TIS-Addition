/*
 * This file is part of the Carpet TIS Addition project, licensed under the
 * GNU Lesser General Public License v3.0
 *
 * Copyright (C) 2026  Fallen_Breath and contributors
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

package carpettisaddition.mixins.carpet.tweaks.bugfixes.fakePlayerLuckPermsKick;

import carpet.patches.EntityPlayerMPFake;
import carpettisaddition.CarpetTISAdditionMod;
import carpettisaddition.utils.ModIds;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.mojang.authlib.GameProfile;
import me.fallenbreath.conditionalmixin.api.annotation.Condition;
import me.fallenbreath.conditionalmixin.api.annotation.Restriction;
import net.luckperms.api.LuckPermsProvider;
import net.minecraft.server.MinecraftServer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;

@Restriction(require = @Condition(ModIds.luckperms))
@Mixin(EntityPlayerMPFake.class)
public abstract class EntityPlayerMPFakeMixin
{
	// LuckPerms loads the data of a player in the login phase, and kicks those without data on join.
	// Fake players have no login phase, so load their data here, before carpet places them in the world
	@WrapOperation(
			method = "createFake",
			at = @At(
					value = "INVOKE",
					target = "Lcarpet/patches/EntityPlayerMPFake;fetchGameProfile(Lnet/minecraft/server/MinecraftServer;Ljava/util/UUID;)Ljava/util/concurrent/CompletableFuture;"
			)
	)
	private static CompletableFuture<GameProfile> fakePlayerLuckPermsKick_loadUserBeforeJoin(MinecraftServer server, UUID uuid, Operation<CompletableFuture<GameProfile>> original)
	{
		// if the loading fails, still let the fake player join, and leave the decision to LuckPerms.
		// A failed future would make carpet give up the spawn silently
		CompletableFuture<?> userFuture = CompletableFuture.completedFuture(uuid)
				.thenCompose(id -> LuckPermsProvider.get().getUserManager().loadUser(id))
				.orTimeout(10, TimeUnit.SECONDS)
				.exceptionally(e -> {
					CarpetTISAdditionMod.LOGGER.warn("Could not load the LuckPerms data of fake player {}", uuid, e);
					return null;
				});
		return original.call(server, uuid).thenCombine(userFuture, (profile, user) -> profile);
	}
}
