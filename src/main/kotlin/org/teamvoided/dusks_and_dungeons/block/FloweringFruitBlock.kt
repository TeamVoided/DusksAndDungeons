package org.teamvoided.dusks_and_dungeons.block

import net.minecraft.core.BlockPos
import net.minecraft.core.Direction
import net.minecraft.server.level.ServerLevel
import net.minecraft.tags.BlockTags
import net.minecraft.util.RandomSource
import net.minecraft.world.InteractionHand
import net.minecraft.world.ItemInteractionResult
import net.minecraft.world.entity.LivingEntity
import net.minecraft.world.entity.player.Player
import net.minecraft.world.item.ItemStack
import net.minecraft.world.level.BlockGetter
import net.minecraft.world.level.Level
import net.minecraft.world.level.LevelAccessor
import net.minecraft.world.level.LevelReader
import net.minecraft.world.level.block.Block
import net.minecraft.world.level.block.Blocks
import net.minecraft.world.level.block.BonemealableBlock
import net.minecraft.world.level.block.SimpleWaterloggedBlock
import net.minecraft.world.level.block.state.BlockState
import net.minecraft.world.level.block.state.StateDefinition
import net.minecraft.world.level.block.state.properties.BlockStateProperties
import net.minecraft.world.level.block.state.properties.BooleanProperty
import net.minecraft.world.level.block.state.properties.IntegerProperty
import net.minecraft.world.level.gameevent.GameEvent
import net.minecraft.world.phys.BlockHitResult
import net.minecraft.world.phys.shapes.CollisionContext
import net.minecraft.world.phys.shapes.VoxelShape
import org.teamvoided.dusks_and_dungeons.util.symmetricalBoxY
import org.teamvoided.voidlib.world.item.isShears

class FloweringFruitBlock(properties: Properties) : Block(properties), BonemealableBlock,
    SimpleWaterloggedBlock {

    init {
        registerDefaultState(
            stateDefinition.any()
                .setValue(AGE, 0)
                .setValue(NO_AGING, false)
        )
    }

    override fun createBlockStateDefinition(builder: StateDefinition.Builder<Block, BlockState>) {
        builder.add(AGE, NO_AGING)
    }

    override fun getShape(state: BlockState, level: BlockGetter, pos: BlockPos, ctx: CollisionContext): VoxelShape {
        val offset = state.getOffset(level, pos)
        return SHAPE_PER_AGE[state.getValue(AGE)].move(offset.x, offset.y, offset.z)
    }

    override fun useItemOn(
        stack: ItemStack, state: BlockState, level: Level, pos: BlockPos,
        player: Player, hand: InteractionHand, hit: BlockHitResult,
    ): ItemInteractionResult {
        if (stack.isShears() && !state.getValue(NO_AGING)) {
            val state2 = state.cycle(NO_AGING)
            level.setBlock(pos, state2, 2)
            level.gameEvent(GameEvent.BLOCK_CHANGE, pos, GameEvent.Context.of(player, state2))
            stack.hurtAndBreak(1, player, LivingEntity.getSlotForHand(hand))
            return ItemInteractionResult.sidedSuccess(level.isClientSide)
        } else return super.useItemOn(stack, state, level, pos, player, hand, hit)
    }

    override fun canSurvive(state: BlockState, level: LevelReader, pos: BlockPos): Boolean {
        return level.getBlockState(pos.above()).`is`(BlockTags.LEAVES)
    }

    override fun updateShape(
        state: BlockState, direction: Direction, neighborState: BlockState,
        level: LevelAccessor, blockPos: BlockPos, neighborPos: BlockPos,
    ): BlockState {
        return if (direction == Direction.UP && !state.canSurvive(level, blockPos))
            Blocks.AIR.defaultBlockState()
        else
            super.updateShape(state, direction, neighborState, level, blockPos, neighborPos)
    }

    override fun isValidBonemealTarget(level: LevelReader, pos: BlockPos, state: BlockState): Boolean {
        return isRandomlyTicking(state)
    }

    override fun isBonemealSuccess(level: Level, random: RandomSource, pos: BlockPos, state: BlockState): Boolean = true

    override fun performBonemeal(level: ServerLevel, random: RandomSource, pos: BlockPos, state: BlockState) {
        advanceAge(level, pos, state)
    }

    override fun isRandomlyTicking(state: BlockState): Boolean = !state.getValue(NO_AGING)

    override fun randomTick(state: BlockState, level: ServerLevel, pos: BlockPos, random: RandomSource) {
        if (random.nextInt(5) == 0) {
            advanceAge(level, pos, state)
        }
    }

    fun advanceAge(level: ServerLevel, pos: BlockPos, state: BlockState) {
        // TODO why is it an emerald block?
        if (state.getValue(AGE) != MAX_AGE)
            level.setBlock(pos, state.cycle(AGE), UPDATE_CLIENTS)
        else
            level.setBlock(pos, Blocks.EMERALD_BLOCK.defaultBlockState(), UPDATE_CLIENTS)
    }

    companion object {

        const val MAX_AGE: Int = 3
        val AGE: IntegerProperty = BlockStateProperties.AGE_3
        val NO_AGING: BooleanProperty = BlockStateProperties.PERSISTENT

        val SHAPE_1 = symmetricalBoxY(4.0, 8.0, 16.0)
        val SHAPE_2 = symmetricalBoxY(3.0, 6.0, 16.0)
        val SHAPE_3 = symmetricalBoxY(2.0, 4.0, 16.0)
        val SHAPE_PER_AGE = arrayOf(SHAPE_1, SHAPE_1, SHAPE_2, SHAPE_3)

    }
}