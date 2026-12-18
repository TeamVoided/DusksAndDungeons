package org.teamvoided.dusks_and_dungeons.block

import com.mojang.serialization.MapCodec
import net.minecraft.advancements.CriteriaTriggers
import net.minecraft.core.BlockPos
import net.minecraft.core.particles.BlockParticleOption
import net.minecraft.core.particles.ParticleTypes
import net.minecraft.server.level.ServerLevel
import net.minecraft.server.level.ServerPlayer
import net.minecraft.sounds.SoundEvents
import net.minecraft.world.entity.Entity
import net.minecraft.world.entity.LivingEntity
import net.minecraft.world.entity.item.PrimedTnt
import net.minecraft.world.entity.vehicle.VehicleEntity
import net.minecraft.world.level.BlockGetter
import net.minecraft.world.level.Level
import net.minecraft.world.level.block.HalfTransparentBlock
import net.minecraft.world.level.block.state.BlockState
import net.minecraft.world.phys.Vec3
import net.minecraft.world.phys.shapes.CollisionContext
import net.minecraft.world.phys.shapes.VoxelShape
import org.teamvoided.dusks_and_dungeons.init.DnDBlocks
import kotlin.math.abs

class CornSyrupBlock(properties: Properties) : HalfTransparentBlock(properties) {

    public override fun codec(): MapCodec<CornSyrupBlock> = CODEC

    override fun getCollisionShape(
        state: BlockState, level: BlockGetter, pos: BlockPos, ctx: CollisionContext,
    ): VoxelShape {
        return SHAPE
    }

    override fun fallOn(level: Level, state: BlockState, pos: BlockPos, entity: Entity, fallDistance: Float) {
        entity.playSound(SoundEvents.HONEY_BLOCK_SLIDE, 1.0f, PITCH)
        if (!level.isClientSide) addRichParticles(entity)

        if (entity.causeFallDamage(fallDistance, 0.2f, level.damageSources().fall())) {
            entity.playSound(
                soundType.fallSound,
                soundType.getVolume() * PITCH, soundType.getPitch() * PITCH
            )
        }
    }

    override fun entityInside(state: BlockState, level: Level, pos: BlockPos, entity: Entity) {
        if (isSliding(pos, entity)) {
            triggerAdvancement(entity, pos)
            updateSlidingVelocity(entity)
            addCollisionEffects(level, entity)
        }

        super.entityInside(state, level, pos, entity)
    }

    private fun isSliding(pos: BlockPos, entity: Entity): Boolean {
        return !entity.onGround() &&
                if (entity.y > pos.y + 0.9375 - 1.0E-7) false
                else if (entity.deltaMovement.y >= -MIN_FALL_SPEED_TO_SLIDE) false
                else {
                    val x = abs(pos.x + 0.5 - entity.x)
                    val z = abs(pos.z + 0.5 - entity.z)
                    val f = 0.4375 + (entity.bbWidth / 2.0f)
                    x + 1.0E-7 > f || z + 1.0E-7 > f
                }
    }

    fun triggerAdvancement(entity: Entity, pos: BlockPos) {
        if (entity is ServerPlayer && entity.level().gameTime % TICKS_PER_SECOND == 0L) {
            CriteriaTriggers.HONEY_BLOCK_SLIDE.trigger(entity, entity.level().getBlockState(pos))
        }
    }

    fun updateSlidingVelocity(entity: Entity) {
        val newDelta = entity.deltaMovement
        entity.deltaMovement = if (newDelta.y < -START_SLIDING_SPEED) {
            val hScale = -THROTTLE_SLIDE_SPEED / newDelta.y
            Vec3(newDelta.x * hScale, -THROTTLE_SLIDE_SPEED, newDelta.z * hScale)
        } else {
            Vec3(newDelta.x, -THROTTLE_SLIDE_SPEED, newDelta.z)
        }

        entity.resetFallDistance()
    }

    fun addCollisionEffects(level: Level, entity: Entity) {
        if (hasSyrupParticles(entity)) {
            if (level.random.nextInt(5) == 0) {
                entity.playSound(SoundEvents.HONEY_BLOCK_SLIDE, 1.0f, PITCH)
            }
            if (!level.isClientSide && level.random.nextInt(5) == 0) {
                addRegularParticles(entity)
            }
        }
    }

    companion object {

        val CODEC: MapCodec<CornSyrupBlock> = simpleCodec(::CornSyrupBlock)

        const val START_SLIDING_SPEED = 0.13
        const val MIN_FALL_SPEED_TO_SLIDE = 0.08
        const val THROTTLE_SLIDE_SPEED = 0.05
        const val TICKS_PER_SECOND = 20
        const val PITCH = 0.5f

        val SHAPE: VoxelShape = box(1.0, 0.0, 1.0, 15.0, 15.0, 15.0)

        fun hasSyrupParticles(entity: Entity): Boolean {
            return entity is LivingEntity || entity is VehicleEntity || entity is PrimedTnt
        }

        fun addRegularParticles(entity: Entity) = addParticles(entity, 5)

        fun addRichParticles(entity: Entity) = addParticles(entity, 10)

        fun addParticles(entity: Entity, count: Int) {
            val level = entity.level()
            if (level is ServerLevel) {
                val blockState = DnDBlocks.CORN_SYRUP_BLOCK.defaultBlockState()
                level.sendParticles(
                    BlockParticleOption(ParticleTypes.BLOCK, blockState),
                    entity.x, entity.y, entity.z, count, 0.0, 0.0, 0.0, 0.0
                )
            }
        }

    }
}