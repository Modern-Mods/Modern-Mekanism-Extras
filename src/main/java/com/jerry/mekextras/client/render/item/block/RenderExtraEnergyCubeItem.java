package com.jerry.mekextras.client.render.item.block;

import net.minecraft.util.LightCoordsUtil;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.item.BlockItem;
import net.minecraft.client.renderer.special.SpecialModelRenderer;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.model.geom.EntityModelSet;
import com.mojang.serialization.MapCodec;
import mekanism.common.tile.TileEntityEnergyCube.CubeSideState;
import mekanism.client.model.energycube.EnergyCubeBakedModel;
import mekanism.client.model.ModelEnergyCore;
import com.jerry.mekextras.client.render.tileentity.RenderExtraEnergyCube;
import com.jerry.mekextras.common.item.block.ItemBlockExtraEnergyCube;
import com.jerry.mekextras.common.tier.ECTier;
import com.jerry.mekextras.common.tier.TierColor;
import com.jerry.mekextras.common.tile.TileEntityExtraEnergyCube;

import mekanism.api.RelativeSide;
import mekanism.client.render.MekanismRenderer;
import mekanism.client.render.item.MekanismISTER;
import mekanism.common.attachments.component.AttachedSideConfig;
import mekanism.common.lib.transmitter.TransmissionType;
import mekanism.common.tile.component.config.DataType;
import mekanism.common.tile.component.config.IPersistentConfigInfo;
import mekanism.common.util.EnumUtils;
import mekanism.common.util.StorageUtils;

import net.minecraft.client.Minecraft;
import mekanism.client.render.lib.MultiBufferSource;
import net.minecraft.world.item.ItemStack;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import org.jetbrains.annotations.NotNull;

public class RenderExtraEnergyCubeItem extends MekanismISTER {

    private final ModelEnergyCore core;

    private RenderExtraEnergyCubeItem(EntityModelSet entityModels) {
        core = new ModelEnergyCore(entityModels);
    }

    @Override
    protected void renderByItem(@NotNull ItemStack stack, @NotNull PoseStack matrix, @NotNull MultiBufferSource renderer, @NotNull SubmitNodeCollector collector,
                             int light, int overlayLight, boolean hasFoil) {
        ECTier tier = ((ItemBlockExtraEnergyCube) stack.getItem()).getAdvancedTier();
        CubeSideState[] sideStates = new CubeSideState[EnumUtils.SIDES.length];
        AttachedSideConfig fallback = ItemBlockExtraEnergyCube.SIDE_CONFIG;
        IPersistentConfigInfo sideConfig = AttachedSideConfig.getStoredConfigInfo(stack, fallback, TransmissionType.ENERGY);
        for (RelativeSide side : EnumUtils.SIDES) {
            DataType dataType = sideConfig.getDataType(side);
            CubeSideState state = CubeSideState.INACTIVE;
            if (dataType != DataType.NONE) {
                state = dataType.canOutput() ? CubeSideState.ACTIVE_LIT : CubeSideState.ACTIVE_UNLIT;
            }
            sideStates[side.ordinal()] = state;
        }
        BlockState blockState = ((BlockItem) stack.getItem()).getBlock().defaultBlockState();
        if (Minecraft.getInstance().getModelManager().getBlockStateModelSet().get(blockState) instanceof EnergyCubeBakedModel model) {
            MekanismRenderer.putQuads(renderer.getBuffer(RenderTypes.entityCutoutCull(TextureAtlas.LOCATION_BLOCKS)), matrix.last(), model.getQuads(sideStates), light, overlayLight, -1);
        }
        double energyPercentage = StorageUtils.getEnergyRatio(stack);
        if (energyPercentage > 0) {
            float ticks = Minecraft.getInstance().gameRenderer.gameRenderState().levelRenderState.gameTime + MekanismRenderer.getPartialTick();
            float scaledTicks = 4 * ticks;
            matrix.pushPose();
            matrix.translate(0.5, 0.5, 0.5);
            matrix.scale(0.4F, 0.4F, 0.4F);
            matrix.translate(0, Math.sin(Math.toRadians(3 * ticks)) / 7, 0);
            matrix.mulPose(Axis.YP.rotationDegrees(scaledTicks));
            matrix.mulPose(RenderExtraEnergyCube.coreVec.rotationDegrees(36F + scaledTicks));
            core.renderModel(matrix, renderer.getBuffer(core.RENDER_TYPE), LightCoordsUtil.FULL_BRIGHT, overlayLight, TierColor.getPackedColor(tier, (float) energyPercentage));
            matrix.popPose();
        }
    }

    public record Unbaked() implements SpecialModelRenderer.Unbaked<ItemStack> {

        public static final MapCodec<Unbaked> CODEC = MapCodec.unit(new Unbaked());

        @NotNull
        @Override
        public MapCodec<Unbaked> type() {
            return CODEC;
        }

        @Override
        public RenderExtraEnergyCubeItem bake(@NotNull SpecialModelRenderer.BakingContext context) {
            return new RenderExtraEnergyCubeItem(context.entityModelSet());
        }
    }
}
