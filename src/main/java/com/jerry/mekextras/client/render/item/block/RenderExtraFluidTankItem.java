package com.jerry.mekextras.client.render.item.block;

import net.minecraft.world.phys.Vec3;
import net.minecraft.client.renderer.special.SpecialModelRenderer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import com.mojang.serialization.MapCodec;
import mekanism.client.render.MekanismRenderType;
import com.jerry.mekextras.client.render.tileentity.RenderExtraFluidTank;

import mekanism.api.fluid.IMekanismFluidHandler;
import mekanism.client.render.MekanismRenderer;
import mekanism.client.render.RenderResizableCuboid;
import mekanism.client.render.item.MekanismISTER;
import mekanism.common.attachments.containers.ContainerType;

import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.fluids.FluidStack;

import com.mojang.blaze3d.vertex.PoseStack;
import org.jetbrains.annotations.NotNull;

public class RenderExtraFluidTankItem extends MekanismISTER {

    @Override
    protected void renderByItem(@NotNull ItemStack stack, @NotNull PoseStack matrix, @NotNull MultiBufferSource renderer, @NotNull SubmitNodeCollector collector,
                             int light, int overlayLight, boolean hasFoil) {
        IMekanismFluidHandler attachment = ContainerType.FLUID.createHandler(stack);
        if (attachment != null) {
            FluidStack fluid = attachment.getFluidInTank(0);
            if (!fluid.isEmpty()) {
                float fluidScale = (float) fluid.getAmount() / attachment.getTankCapacity(0);
                if (fluidScale > 0) {
                    RenderResizableCuboid.renderCube(RenderExtraFluidTank.getFluidModel(fluid, fluidScale), matrix.last(), renderer.getBuffer(MekanismRenderType.BLOCK_TRANSLUCENT), MekanismRenderer.getColorARGB(fluid, fluidScale), MekanismRenderer.calculateGlowLight(light, fluid), overlayLight, RenderResizableCuboid.FaceDisplay.BOTH, Vec3.ZERO, null);
                }
            }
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
        public RenderExtraFluidTankItem bake(@NotNull SpecialModelRenderer.BakingContext context) {
            return new RenderExtraFluidTankItem();
        }
    }
}
