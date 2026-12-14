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

package carpettisaddition.commands.possession.compat.fabricpermissionsapiv0;

import com.bawnorton.mixinsquared.adjuster.tools.AdjustableAnnotationNode;
import com.bawnorton.mixinsquared.api.MixinAnnotationAdjuster;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.MethodNode;

import java.util.List;

public class PermissionsMixinAdjuster implements MixinAnnotationAdjuster
{
	private static final String PERMISSIONS_MIXIN = "carpettisaddition.mixins.command.possession.compat.fabricpermissionsapiv0.PermissionsMixin";

	@Override
	public AdjustableAnnotationNode adjust(List<String> targetClassNames, String mixinClassName, MethodNode handlerNode, AdjustableAnnotationNode annotationNode)
	{
		if ((PERMISSIONS_MIXIN.equals(mixinClassName) || (PERMISSIONS_MIXIN + "_Old").equals(mixinClassName)) && handlerNode.name.equals("possession_checkAccountPermissions"))
		{
			// older Fabric Mixin rejects public static interface injectors at higher compatibility levels
			// mark the handler private synthetic so it stays valid in Java 8 bytecode (FabricMC/Mixin#156)
			handlerNode.access = (handlerNode.access & ~Opcodes.ACC_PUBLIC) | Opcodes.ACC_PRIVATE | Opcodes.ACC_SYNTHETIC;
		}
		return annotationNode;
	}
}
