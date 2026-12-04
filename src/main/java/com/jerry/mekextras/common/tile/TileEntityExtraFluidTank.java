package com.jerry.mekextras.common.tile;

import mekanism.common.util.RegistryUtils;
import mekanism.common.capabilities.LegacyCapabilityCache;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.core.component.DataComponentGetter;
import com.jerry.mekextras.common.block.attribute.ExtraAttribute;
import com.jerry.mekextras.common.capabilities.fluid.ExtraFluidTankFluidTank;
import com.jerry.mekextras.common.tier.FTTier;

import mekanism.api.Action;
import mekanism.api.IConfigurable;
import mekanism.api.IContentsListener;
import mekanism.api.SerializationConstants;
import mekanism.common.Mekanism;
import mekanism.common.attachments.containers.ContainerType;
import mekanism.common.capabilities.Capabilities;
import mekanism.common.capabilities.holder.fluid.FluidTankHelper;
import mekanism.common.capabilities.holder.fluid.IFluidTankHolder;
import mekanism.common.capabilities.holder.slot.IInventorySlotHolder;
import mekanism.common.capabilities.holder.slot.InventorySlotHelper;
import mekanism.common.config.MekanismConfig;
import mekanism.common.integration.computer.ComputerException;
import mekanism.common.integration.computer.SpecialComputerMethodWrapper;
import mekanism.common.integration.computer.annotation.ComputerMethod;
import mekanism.common.integration.computer.annotation.WrappingComputerMethod;
import mekanism.common.inventory.container.MekanismContainer;
import mekanism.common.inventory.container.slot.SlotOverlay;
import mekanism.common.inventory.container.sync.SyncableEnum;
import mekanism.common.inventory.slot.FluidInventorySlot;
import mekanism.common.inventory.slot.OutputInventorySlot;
import mekanism.common.registries.MekanismDataComponents;
import mekanism.common.tile.base.TileEntityMekanism;
import mekanism.common.tile.component.ITileComponent;
import mekanism.common.tile.interfaces.IFluidContainerManager;
import mekanism.common.upgrade.FluidTankUpgradeData;
import mekanism.common.upgrade.IUpgradeData;
import mekanism.common.util.FluidUtils;
import mekanism.common.util.MekanismUtils;
import mekanism.common.util.NBTUtils;

import net.minecraft.SharedConstants;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.component.DataComponentMap;
import net.minecraft.core.component.DataComponentPatch;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluid;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;

import com.mojang.serialization.DataResult;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.Collections;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

public class TileEntityExtraFluidTank extends TileEntityMekanism implements IConfigurable, IFluidContainerManager {

    @WrappingComputerMethod(wrapper = SpecialComputerMethodWrapper.ComputerFluidTankWrapper.class,
                            methodNames = { "getStored", "getCapacity", "getNeeded",
                                    "getFilledPercentage" },
                            docPlaceholder = "tank")
    public ExtraFluidTankFluidTank fluidTank;

    private ContainerEditMode editMode = ContainerEditMode.BOTH;

    public FTTier tier;

    public int valve;
    @NotNull
    public FluidStack valveFluid = FluidStack.EMPTY;
    private List<LegacyCapabilityCache<IFluidHandler>> fluidHandlerBelow = Collections.emptyList();

    public float prevScale;

    private boolean needsPacket;

    @WrappingComputerMethod(wrapper = SpecialComputerMethodWrapper.ComputerIInventorySlotWrapper.class, methodNames = "getInputItem", docPlaceholder = "input slot")
    FluidInventorySlot inputSlot;
    @WrappingComputerMethod(wrapper = SpecialComputerMethodWrapper.ComputerIInventorySlotWrapper.class, methodNames = "getOutputItem", docPlaceholder = "output slot")
    OutputInventorySlot outputSlot;

    private int lastLightLevel;
    private int lightUpdateDelay;

    public TileEntityExtraFluidTank(Holder<Block> blockProvider, BlockPos pos, BlockState state) {
        super(blockProvider, pos, state);
    }

    @Override
    protected void presetVariables() {
        super.presetVariables();
        tier = ExtraAttribute.getAdvancedTier(getBlockHolder(), FTTier.class);
    }

    @NotNull
    @Override
    protected IFluidTankHolder getInitialFluidTanks(IContentsListener listener) {
        FluidTankHelper builder = FluidTankHelper.forSide(this::getDirection);
        builder.addTank(fluidTank = ExtraFluidTankFluidTank.create(this, listener));
        return builder.build();
    }

    @NotNull
    @Override
    protected IInventorySlotHolder getInitialInventory(IContentsListener listener) {
        InventorySlotHelper builder = InventorySlotHelper.forSide(this::getDirection);
        builder.addSlot(inputSlot = FluidInventorySlot.input(fluidTank, listener, 146, 19));
        builder.addSlot(outputSlot = OutputInventorySlot.at(listener, 146, 51));
        inputSlot.setSlotOverlay(SlotOverlay.INPUT);
        outputSlot.setSlotOverlay(SlotOverlay.OUTPUT);
        return builder.build();
    }

    @Override
    protected void onUpdateClient() {
        super.onUpdateClient();
        checkLight();
    }

    private void checkLight() {
        if (lightUpdateDelay > 0) {
            lightUpdateDelay--;
            if (lightUpdateDelay == 0) {
                int lightLevel = getBlockState().getLightEmission(level, worldPosition);
                if (lightLevel != lastLightLevel) {
                    lastLightLevel = lightLevel;
                    level.getLightEngine().checkBlock(worldPosition);
                }
            }
        }
    }

    @Override
    protected boolean onUpdateServer() {
        boolean sendUpdatePacket = super.onUpdateServer();
        if (valve > 0) {
            valve--;
            if (valve == 0) {
                valveFluid = FluidStack.EMPTY;
                needsPacket = true;
            }
        }

        float scale = MekanismUtils.getScale(prevScale, fluidTank);
        if (scale != prevScale) {
            if (prevScale == 0 || scale == 0) {
                // If it was empty and no longer is, or wasn't empty and now is empty we want to recheck the block
                // lighting
                // as the fluid may have changed and have a light value
                if (lightUpdateDelay == 0) {
                    lightUpdateDelay = prevScale == 0 ? 1 : MekanismConfig.general.blockDeactivationDelay.get();
                }
            }
            prevScale = scale;
            sendUpdatePacket = true;
        }
        inputSlot.handleTank(outputSlot, editMode);
        if (getActive()) {
            if (fluidHandlerBelow.isEmpty()) {
                fluidHandlerBelow = List.of(Capabilities.FLUID.createCache((ServerLevel) level, worldPosition.below(), Direction.UP));
            }
            FluidUtils.emit(fluidHandlerBelow, fluidTank, tier.getOutput());
        }
        if (needsPacket) {
            sendUpdatePacket = true;
            needsPacket = false;
        }
        return sendUpdatePacket;
    }

    @Override
    public void writeSustainedData(ValueOutput data) {
        super.writeSustainedData(data);
        NBTUtils.writeEnum(data, SerializationConstants.EDIT_MODE, editMode);
    }

    @Override
    public void readSustainedData(ValueInput data) {
        super.readSustainedData(data);
        NBTUtils.setEnumIfPresent(data, SerializationConstants.EDIT_MODE, ContainerEditMode.BY_ID, mode -> editMode = mode);
    }

    @Override
    protected void collectImplicitComponents(@NotNull DataComponentMap.Builder builder) {
        super.collectImplicitComponents(builder);
        builder.set(MekanismDataComponents.EDIT_MODE, editMode);
    }

    @Override
    protected void applyImplicitComponents(@NotNull DataComponentGetter input) {
        super.applyImplicitComponents(input);
        editMode = input.getOrDefault(MekanismDataComponents.EDIT_MODE, editMode);
    }

    @Override
    public int getRedstoneLevel() {
        return MekanismUtils.redstoneLevelFromContents(fluidTank.getFluidAmount(), fluidTank.getCapacity());
    }

    @Override
    protected boolean makesComparatorDirty(ContainerType<?, ?, ?> type) {
        return type == ContainerType.FLUID;
    }

    @NotNull
    @Override
    public FluidStack insertFluid(int tank, @NotNull FluidStack stack, @Nullable Direction side, @NotNull Action action) {
        return insertExcess(stack, side, action, super.insertFluid(tank, stack, side, action));
    }

    @NotNull
    @Override
    public FluidStack insertFluid(@NotNull FluidStack stack, @Nullable Direction side, @NotNull Action action) {
        return insertExcess(stack, side, action, super.insertFluid(stack, side, action));
    }

    private FluidStack insertExcess(@NotNull FluidStack stack, @Nullable Direction side, @NotNull Action action, @NotNull FluidStack remainder) {
        if (side == Direction.UP && action.execute() && remainder.getAmount() < stack.getAmount() && !isRemote()) {
            if (valve == 0) {
                needsPacket = true;
            }
            valve = SharedConstants.TICKS_PER_SECOND;
            valveFluid = stack.copyWithAmount(1);
        }
        return remainder;
    }

    @Override
    public InteractionResult onSneakRightClick(Player player) {
        if (!isRemote()) {
            setActive(!getActive());
            Level world = getLevel();
            if (world != null) {
                world.playSound(null, getBlockPos().getX(), getBlockPos().getY(), getBlockPos().getZ(), SoundEvents.UI_BUTTON_CLICK.value(), SoundSource.BLOCKS, 0.3F, 1);
            }
        }
        return InteractionResult.SUCCESS;
    }

    @Override
    public InteractionResult onRightClick(Player player) {
        return InteractionResult.PASS;
    }

    @Override
    @ComputerMethod
    public ContainerEditMode getContainerEditMode() {
        return editMode;
    }

    @Override
    public void nextMode() {
        editMode = editMode.getNext();
        markForSave();
    }

    @Override
    public void previousMode() {
        editMode = editMode.getPrevious();
        setChanged();
    }

    @Override
    public void parseUpgradeData(HolderLookup.Provider provider, @NotNull IUpgradeData upgradeData) {
        if (upgradeData instanceof FluidTankUpgradeData data) {
            redstone = data.redstone;
            inputSlot.setStack(data.inputSlot.getStack());
            outputSlot.setStack(data.outputSlot.getStack());
            editMode = data.editMode;
            fluidTank.setStack(data.stored);
            ITileComponent.loadFromTag(provider, data.components, getComponents());
        } else {
            super.parseUpgradeData(provider, upgradeData);
        }
    }

    @NotNull
    @Override
    public FluidTankUpgradeData getUpgradeData(HolderLookup.Provider provider) {
        return new FluidTankUpgradeData(provider, redstone, inputSlot, outputSlot, editMode, fluidTank.getFluid(), getComponents());
    }

    @Override
    public void addContainerTrackers(MekanismContainer container) {
        super.addContainerTrackers(container);
        container.track(SyncableEnum.create(ContainerEditMode.BY_ID, ContainerEditMode.BOTH, () -> editMode, value -> editMode = value));
    }

    @Override
    public void writeReducedUpdateTag(@NotNull ValueOutput updateTag) {
        super.writeReducedUpdateTag(updateTag);
        // updateTag.put(SerializationConstants.FLUID, fluidTank.getFluid().saveOptional(provider));
        // updateTag.put(SerializationConstants.VALVE, valveFluid.saveOptional(provider));
        updateTag.putFloat(SerializationConstants.SCALE, prevScale);
        // TODO - 1.21: Re-evaluate this alternate encoding further
        CompoundTag fluidData = new CompoundTag();
        FluidStack fluid = fluidTank.getFluid();
        if (fluid.isEmpty()) {
            fluid = valveFluid;
        } else {
            fluidData.putInt(SerializationConstants.AMOUNT, fluid.getAmount());
        }
        if (!fluid.isEmpty()) {
            // Note: This should never be null as it returns a reference holder
            // We throw if it is, so that we can find the bug if it gets introduced during porting
            Identifier key = Objects.requireNonNull(RegistryUtils.getName(fluid.typeHolder()), "Resource key should always be present");
            fluidData.putString(SerializationConstants.ID, key.toString());
            if (!fluid.isComponentsPatchEmpty()) {
                // Note: This isn't necessarily optimal, but it does mean in general we can avoid codecs unless it
                // happens to be a fluid that
                // does have component data
                DataResult<Tag> componentData = DataComponentPatch.CODEC.encodeStart(getLevel().registryAccess().createSerializationContext(NbtOps.INSTANCE), fluid.getComponentsPatch());
                if (componentData.isSuccess()) {
                    fluidData.put(SerializationConstants.DATA, componentData.getOrThrow());
                } else {
                    componentData.ifError(error -> Mekanism.logger.error("Failed to encode fluid stack component data: {}", error.message()));
                }
            }
            fluidData.putBoolean(SerializationConstants.VALVE, !valveFluid.isEmpty());
            updateTag.store(SerializationConstants.FLUID, CompoundTag.CODEC, fluidData);
        }
    }

    @Override
    public void handleUpdateTag(@NotNull ValueInput tag) {
        super.handleUpdateTag(tag);
        // NBTUtils.setFluidStackIfPresent(provider, tag, SerializationConstants.FLUID, fluid ->
        // fluidTank.setStack(fluid));
        // NBTUtils.setFluidStackIfPresent(provider, tag, SerializationConstants.VALVE, fluid -> valveFluid = fluid);
        NBTUtils.setFloatIfPresent(tag, SerializationConstants.SCALE, scale -> {
            if (lightUpdateDelay == 0 && MekanismUtils.scaleChanged(prevScale, scale)) {
                if (prevScale == 0 || scale == 0) {
                    // If it was empty and no longer is, or wasn't empty and now is empty we want to recheck the block
                    // lighting
                    // as the fluid may have changed and have a light value, mark that the client should update the
                    // light value
                    // Note: If we previously had no fluid, we queue the lighting for the next client tick
                    lightUpdateDelay = prevScale == 0 ? 1 : MekanismConfig.general.blockDeactivationDelay.get();
                }
            }
            prevScale = scale;
        });

        boolean unsetFluid = true;
        Optional<CompoundTag> storedFluidData = tag.read(SerializationConstants.FLUID, CompoundTag.CODEC);
        if (storedFluidData.isPresent()) {
            CompoundTag fluidData = storedFluidData.get();
            if (!fluidData.isEmpty()) {
                String fluidId = fluidData.getStringOr(SerializationConstants.ID, "");
                Optional<Holder.Reference<Fluid>> holder = Optional.ofNullable(Identifier.tryParse(fluidId)).flatMap(BuiltInRegistries.FLUID::get);
                if (holder.isEmpty()) {
                    Mekanism.logger.info("Received update packet for a fluid tank for an unregistered fluid with expected id: {}", fluidId);
                } else {
                    Holder.Reference<Fluid> fluidType = holder.get();
                    DataComponentPatch patch = DataComponentPatch.EMPTY;
                    int amount = fluidData.getIntOr(SerializationConstants.AMOUNT, 0);
                    if (fluidData.contains(SerializationConstants.DATA)) {
                        DataResult<DataComponentPatch> componentPatch = DataComponentPatch.CODEC.parse(
                                tag.lookup().createSerializationContext(NbtOps.INSTANCE),
                                fluidData.get(SerializationConstants.DATA));
                        if (componentPatch.isSuccess()) {
                            patch = componentPatch.getOrThrow();
                        } else {
                            componentPatch.ifError(error -> Mekanism.logger.info("Received update packet for a fluid tank storing {}, and could not decode the data component patch: {}",
                                    fluidId, error.message()));
                        }
                    }
                    // We actually have something to set, so mark that we shouldn't reset the stored fluid data
                    unsetFluid = false;
                    if (amount == 0) {
                        fluidTank.setEmpty();
                    } else {
                        fluidTank.setStack(new FluidStack(fluidType, amount, patch));
                    }
                    if (fluidData.getBooleanOr(SerializationConstants.VALVE, false)) {
                        valveFluid = new FluidStack(fluidType, 1, patch);
                    } else {
                        valveFluid = FluidStack.EMPTY;
                    }
                }
            }
        }
        if (unsetFluid) {
            fluidTank.setEmpty();
            valveFluid = FluidStack.EMPTY;
        }
    }

    // Methods relating to IComputerTile
    @ComputerMethod(requiresPublicSecurity = true)
    void setContainerEditMode(ContainerEditMode mode) throws ComputerException {
        validateSecurityIsPublic();
        if (editMode != mode) {
            editMode = mode;
            markForSave();
        }
    }

    @ComputerMethod(requiresPublicSecurity = true)
    void incrementContainerEditMode() throws ComputerException {
        validateSecurityIsPublic();
        nextMode();
    }

    @ComputerMethod(requiresPublicSecurity = true)
    void decrementContainerEditMode() throws ComputerException {
        validateSecurityIsPublic();
        previousMode();
    }
    // End methods IComputerTile
}
