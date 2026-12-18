package org.teamvoided.dusks_and_dungeons.block

import net.minecraft.core.BlockPos
import net.minecraft.world.entity.Entity
import net.minecraft.world.entity.player.Player
import net.minecraft.world.level.BlockGetter
import net.minecraft.world.level.Level
import net.minecraft.world.level.block.state.BlockState
import net.minecraft.world.phys.Vec3
import net.minecraft.world.phys.shapes.CollisionContext
import net.minecraft.world.phys.shapes.VoxelShape
import org.teamvoided.dusks_and_dungeons.data.tags.DnDEntityTypeTags

class CornStalkBlock(properties: Properties) : TripleTallPlantBlock(properties) {

    override fun getShape(state: BlockState, level: BlockGetter, pos: BlockPos, ctx: CollisionContext): VoxelShape {
        val offset = state.getOffset(level, pos)
        return super.getShape(state, level, pos, ctx).move(offset.x, offset.y, offset.z)
    }

    override fun entityInside(state: BlockState, level: Level, pos: BlockPos, entity: Entity) {
        if (entity is Player && !entity.isCreative) {
            entity.makeStuckInBlock(
                state, if (entity.isSprinting) SPRINT_MOVEMENT_MULTIPLIER else MOVEMENT_MULTIPLIER
            )
        }
        else if (!entity.type.`is`(DnDEntityTypeTags.NO_CORN_SLOWDOWN)) {
            entity.makeStuckInBlock(state, NON_PLAYER_MULTIPLIER)
        }
    }

    companion object {

        val SPRINT_MOVEMENT_MULTIPLIER = Vec3(0.1, 1.0, 0.1)
        val MOVEMENT_MULTIPLIER = Vec3(0.01, 1.0, 0.01)
        val NON_PLAYER_MULTIPLIER = Vec3(0.5, 1.0, 0.5)

    }
}