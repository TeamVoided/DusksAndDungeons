/*
 * TODO(cleanup)
 */

package org.teamvoided.dusks_and_dungeons.block

import net.minecraft.core.BlockPos
import net.minecraft.core.Direction
import net.minecraft.server.level.ServerLevel
import net.minecraft.util.RandomSource
import net.minecraft.world.entity.Entity
import net.minecraft.world.entity.LivingEntity
import net.minecraft.world.entity.monster.Ravager
import net.minecraft.world.item.ItemStack
import net.minecraft.world.item.context.BlockPlaceContext
import net.minecraft.world.level.*
import net.minecraft.world.level.block.Block
import net.minecraft.world.level.block.Blocks
import net.minecraft.world.level.block.BonemealableBlock
import net.minecraft.world.level.block.state.BlockState
import net.minecraft.world.level.block.state.StateDefinition
import net.minecraft.world.level.block.state.properties.BlockStateProperties
import net.minecraft.world.level.block.state.properties.IntegerProperty
import net.minecraft.world.phys.shapes.CollisionContext
import net.minecraft.world.phys.shapes.Shapes
import net.minecraft.world.phys.shapes.VoxelShape
import org.teamvoided.dusks_and_dungeons.block.extra.TripleBlockSection
import org.teamvoided.dusks_and_dungeons.init.DnDBlocks
import org.teamvoided.dusks_and_dungeons.util.cropGetGrowthSpeed
import org.teamvoided.dusks_and_dungeons.util.cropHasSufficientLight
import java.lang.Integer.min

// TODO fix corn deleting bedrock
open class CornCropBlock(properties: Properties) : TripleTallPlantBlock(properties), BonemealableBlock {

    init {
        registerDefaultState(
            stateDefinition.any()
                .setValue(SECTION, TripleBlockSection.BOTTOM)
        )
    }

    override fun createBlockStateDefinition(builder: StateDefinition.Builder<Block, BlockState>) {
        super.createBlockStateDefinition(builder)
        builder.add(AGE)
    }

    override fun getShape(state: BlockState, level: BlockGetter, pos: BlockPos, ctx: CollisionContext): VoxelShape {
        val age = state.getValue(AGE)
        if (age % 2 != 0) {
            return FULL_SHAPE
        }
        val section = state.getValue(SECTION)
        return if (
            (age == 0 && section == TripleBlockSection.BOTTOM) ||
            (age == 2 && section == TripleBlockSection.MIDDLE) ||
            (age == 4 && section == TripleBlockSection.TOP)
        )
            HALF_SHAPE
        else
            FULL_SHAPE
    }

    override fun getStateForPlacement(ctx: BlockPlaceContext): BlockState = defaultBlockState()

    public override fun updateShape(
        state: BlockState, direction: Direction, neighborState: BlockState,
        level: LevelAccessor, pos: BlockPos, neighborPos: BlockPos,
    ): BlockState {
        val blockSection = state.getValue(SECTION)
        return if (heightAtAge(state.getValue(AGE), 3)) {
            super.updateShape(state, direction, neighborState, level, pos, neighborPos)
        } else if (
            heightAtAge(state.getValue(AGE), 2) &&
            (direction.axis == Direction.Axis.Y) &&
            !(blockSection == TripleBlockSection.MIDDLE && direction == Direction.UP) &&
            !state.canSurvive(level, pos)
        ) {
            Blocks.AIR.defaultBlockState()
        } else {
            if (state.canSurvive(level, pos)) state
            else Blocks.AIR.defaultBlockState()
        }
    }

    override fun neighborUpdatesAboveAndBelow(state: BlockState, dir: Direction, neighborState: BlockState): Boolean {
        if (heightAtAge(state.getValue(AGE), 3)) {
            return super.neighborUpdatesAboveAndBelow(state, dir, neighborState)
        } else if (heightAtAge(state.getValue(AGE), 2)) {
            val section = state.getValue(SECTION)
            return ((dir == Direction.UP && section != TripleBlockSection.MIDDLE && neighborState.`is`(this)) ||
                    (dir == Direction.DOWN && section != TripleBlockSection.BOTTOM && neighborState.`is`(this)))
        } else {
            return true
        }
    }

    public override fun canSurvive(state: BlockState, level: LevelReader, pos: BlockPos): Boolean {
        return if (isLowestSection(state) && !hasEnoughLight(level, pos))
            false
        else
            super.canSurvive(state, level, pos)
    }

    override fun mayPlaceOn(floor: BlockState, level: BlockGetter, pos: BlockPos): Boolean = floor.`is`(Blocks.FARMLAND)

    public override fun entityInside(state: BlockState, level: Level, pos: BlockPos, entity: Entity) {
        if (entity is Ravager && level.gameRules.getBoolean(GameRules.RULE_MOBGRIEFING)) {
            level.destroyBlock(pos, true, entity)
        }
        super.entityInside(state, level, pos, entity)
    }

    public override fun canBeReplaced(state: BlockState, ctx: BlockPlaceContext): Boolean = false

    override fun setPlacedBy(level: Level, pos: BlockPos, state: BlockState, entity: LivingEntity?, stack: ItemStack) {
    }

    public override fun isRandomlyTicking(state: BlockState): Boolean {
        return state.getValue(SECTION) == TripleBlockSection.BOTTOM && !isMaxAge(state)
    }

    public override fun randomTick(state: BlockState, level: ServerLevel, pos: BlockPos, random: RandomSource) {
        val moisture = cropGetGrowthSpeed(this, level, pos)
        if (random.nextInt((25f / moisture).toInt() + 1) == 0) {
            grow(level, state, pos, 1)
        }
    }

    open fun cornStalk(): Block = DnDBlocks.CORN

    open fun nextState(oldState: BlockState, age: Int): BlockState {
        return if (age >= 6)
            cornStalk().defaultBlockState()
        else
            oldState.setValue(SECTION, TripleBlockSection.BOTTOM)
    }

    @Suppress("SameParameterValue")
    private fun grow(level: ServerLevel, state: BlockState, pos: BlockPos, amount: Int) {
        val newAge = min((state.getValue(AGE) + amount), MAX_AGE)
        if (canGrow(level, pos, state, newAge)) {
            val blockState = nextState(state, newAge).trySetValue(AGE, newAge)
            level.setBlock(pos, blockState, UPDATE_CLIENTS)
            val height = heightAtAge(newAge)
            if (height >= 2) {
                level.setBlock(pos.above(), blockState.setValue(SECTION, TripleBlockSection.MIDDLE), UPDATE_CLIENTS)
                if (height >= 3) {
                    level.setBlock(
                        pos.above(2),
                        blockState.setValue(SECTION, TripleBlockSection.TOP),
                        UPDATE_CLIENTS
                    )
                }
            }
        }
    }

    private fun isMaxAge(state: BlockState): Boolean = state.getValue(AGE) >= MAX_AGE

    private fun canGrow(level: LevelReader, pos: BlockPos, state: BlockState, age: Int): Boolean {
        return !isMaxAge(state) && hasEnoughLight(level, pos) && (age > 1 || canGrowInto(level, pos.above()))
    }

    private fun canGrowInto(level: LevelReader, pos: BlockPos): Boolean {
        val state = level.getBlockState(pos)
        return state.isAir || state.`is`(this)
    }

    private fun getLowerHalf(level: LevelReader, pos: BlockPos, state: BlockState): LowerHalfInfo? {
        if (isLowestSection(state)) {
            return LowerHalfInfo(pos, state)
        } else {
            val blockPosDown = pos.below(if (state.getValue(SECTION) == TripleBlockSection.MIDDLE) 1 else 2)
            val blockState = level.getBlockState(blockPosDown)
            return if (isLowestSection(blockState)) LowerHalfInfo(blockPosDown, blockState)
            else null
        }
    }

    override fun isValidBonemealTarget(world: LevelReader, pos: BlockPos, state: BlockState): Boolean {
        val lowerHalfInfo = getLowerHalf(world, pos, state)
        return if (lowerHalfInfo == null) false
        else canGrow(world, lowerHalfInfo.pos, lowerHalfInfo.state, lowerHalfInfo.state.getValue(AGE) + 1)
    }

    override fun isBonemealSuccess(world: Level, random: RandomSource, pos: BlockPos, state: BlockState): Boolean = true

    override fun performBonemeal(world: ServerLevel, random: RandomSource, pos: BlockPos, state: BlockState) {
        val lowerHalfInfo = getLowerHalf(world, pos, state)
        if (lowerHalfInfo != null) {
            grow(world, lowerHalfInfo.state, lowerHalfInfo.pos, 1)
        }
    }

    class LowerHalfInfo(val pos: BlockPos, val state: BlockState)

    companion object {

        /**
         * This includes stage 6, which is the stalk block
         */
        const val MAX_AGE: Int = 6
        val AGE: IntegerProperty = BlockStateProperties.AGE_5

        private val FULL_SHAPE = Shapes.block()
        private val HALF_SHAPE = box(0.0, 0.0, 0.0, 16.0, 8.0, 16.0)

        private fun hasEnoughLight(world: LevelReader, pos: BlockPos): Boolean = cropHasSufficientLight(world, pos)

        private fun isLowestSection(state: BlockState): Boolean {
            return state.hasProperty(SECTION) && state.getValue(SECTION) == TripleBlockSection.BOTTOM
        }

        private fun heightAtAge(age: Int, height: Int): Boolean {
            return ((height == 1 && age < 2) ||
                    (height == 2 && age < 4) ||
                    (height == 3))
        }

        fun heightAtAge(age: Int): Int = (age / 2) + 1

    }
}
