package com.jerry.mekextras.client.render.tileentity;

import net.minecraft.client.renderer.rendertype.RenderType;
import mekanism.client.model.ModelEnergyCore;
import com.jerry.mekextras.common.tier.TierColor;
import com.jerry.mekextras.common.tile.TileEntityExtraEnergyCube;

import mekanism.api.annotations.NothingNullByDefault;
import mekanism.client.render.RenderTickHandler;
import mekanism.client.render.tileentity.ModelTileEntityRenderer;
import mekanism.common.base.ProfilerConstants;
import mekanism.common.util.MekanismUtils;

import net.minecraft.util.LightCoordsUtil;
import mekanism.client.render.lib.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.util.profiling.ProfilerFiller;
import net.minecraft.world.phys.Vec3;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import org.jetbrains.annotations.NotNull;
import org.joml.Vector3f;

@NothingNullByDefault
public class RenderExtraEnergyCube extends ModelTileEntityRenderer<TileEntityExtraEnergyCube, ModelEnergyCore> {

    public static final Axis coreVec = Axis.of(new Vector3f(0.0F, MekanismUtils.ONE_OVER_ROOT_TWO, MekanismUtils.ONE_OVER_ROOT_TWO));

    public RenderExtraEnergyCube(BlockEntityRendererProvider.Context context) {
        super(context, ModelEnergyCore::new);
    }

    @Override
    protected void render(@NotNull TileEntityExtraEnergyCube tile, float partialTick, @NotNull PoseStack matrix, MultiBufferSource renderer, int light, int overlayLight, ProfilerFiller profiler) {
        float energyScale = tile.getEnergyScale();
        Vec3 renderPos = Vec3.atCenterOf(tile.getBlockPos());
        RenderTickHandler.addTransparentRenderer(new RenderTickHandler.LazyRender() {

            @Override
            public void render(Vec3 camera, VertexConsumer buffer, PoseStack poseStack, int renderTick, float partialTick, ProfilerFiller profiler) {
                float ticks = renderTick + partialTick;
                float scaledTicks = 4 * ticks;
                poseStack.pushPose();
                Vec3 offset = renderPos.subtract(camera);
                poseStack.translate(offset.x, offset.y, offset.z);
                poseStack.scale(0.4F, 0.4F, 0.4F);
                poseStack.translate(0, Math.sin(Math.toRadians(3 * ticks)) / 7, 0);
                poseStack.mulPose(Axis.YP.rotationDegrees(scaledTicks));
                poseStack.mulPose(coreVec.rotationDegrees(36F + scaledTicks));
                model.renderModel(poseStack, buffer, LightCoordsUtil.FULL_BRIGHT, overlayLight, TierColor.getPackedColor(tile.getAdvanceTier(), energyScale));
                poseStack.popPose();
            }

            @Override
            @NotNull
            public Vec3 getCenterPos(float partialTick) {
                return renderPos;
            }

            @Override
            @NotNull
            public String getProfilerSection() {
                return ProfilerConstants.ENERGY_CUBE_CORE;
            }

            @Override
            @NotNull
            public RenderType getRenderType() {
                return ModelEnergyCore.BATCHED_RENDER_TYPE;
            }
        });
    }

    @Override
    protected String getProfilerSection() {
        return ProfilerConstants.ENERGY_CUBE;
    }

    @Override
    public boolean shouldRender(TileEntityExtraEnergyCube tile, Vec3 camera) {
        return tile.getEnergyScale() > 0 && super.shouldRender(tile, camera);
    }
}
