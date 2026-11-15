package github.com.gengyoubo.TCt.arcane;

import github.com.gengyoubo.TCt.TCt;
import github.com.gengyoubo.TCt.compat.tc4.Tc4WandBridge;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.Containers;
import net.minecraft.world.item.ItemStack;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundBlockUpdatePacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.network.PacketDistributor;
import slimeknights.tconstruct.library.materials.definition.MaterialId;
import slimeknights.tconstruct.tables.block.TinkersAnvilBlock;
import slimeknights.tconstruct.tables.block.entity.table.TinkerStationBlockEntity;
import slimeknights.tconstruct.tables.TinkerTables;

@Mod.EventBusSubscriber(modid = TCt.MOD_ID)
public final class ArcaneAnvilConversion {
    private ArcaneAnvilConversion() { }
    private static final SoundEvent WAND_SOUND = SoundEvent.createVariableRangeEvent(ResourceLocation.fromNamespaceAndPath("thaumcraft", "wand"));

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void use(PlayerInteractEvent.RightClickBlock event) {
        var level = event.getLevel();
        var pos = event.getPos();
        BlockState original = level.getBlockState(pos);
        boolean reverting = original.is(ArcaneAnvil.BLOCK.get());
        if (!event.getEntity().isShiftKeyDown() || (!(original.getBlock() instanceof TinkersAnvilBlock) && !original.is(TinkerTables.scorchedAnvil.get()))
                || !Tc4WandBridge.available()
                || !Tc4WandBridge.isHostWand(event.getItemStack())) return;
        if (!(level.getBlockEntity(pos) instanceof TinkerStationBlockEntity old) || old.getContainerSize() > 6) return;
        event.setCanceled(true);
        event.setCancellationResult(InteractionResult.sidedSuccess(level.isClientSide));
        if (level.isClientSide) return;
        var data = old.saveWithoutMetadata();
        ItemStack storedWand = old instanceof ArcaneAnvilBlockEntity arcane ? arcane.wandSlot().getItem(0).copy() : ItemStack.EMPTY;
        BlockState replacement = (reverting ? TinkerTables.tinkersAnvil.get() : ArcaneAnvil.BLOCK.get()).defaultBlockState();
        for (Property<?> property : original.getProperties()) replacement = copy(original, replacement, property);
        old.clearContent();
        if (old instanceof ArcaneAnvilBlockEntity arcane) arcane.wandSlot().clearContent();
        if (!level.setBlock(pos, replacement, 3) || !(level.getBlockEntity(pos) instanceof TinkerStationBlockEntity)) {
            level.setBlock(pos, original, 3);
            var restored = level.getBlockEntity(pos);
            if (restored != null) { restored.load(data); restored.setChanged(); }
            return;
        }
        var next = (TinkerStationBlockEntity) level.getBlockEntity(pos);
        next.load(data);
        next.setChanged();
        if (!storedWand.isEmpty()) Containers.dropItemStack(level, pos.getX(), pos.getY(), pos.getZ(), storedWand);
        level.sendBlockUpdated(pos, replacement, replacement, 3);
        if (reverting && level instanceof ServerLevel server) {
            // Send the new block before its data, so clients apply the material to the new tile.
            var tracking = PacketDistributor.TRACKING_CHUNK.with(() -> server.getChunkAt(pos));
            tracking.send(new ClientboundBlockUpdatePacket(pos, replacement));
            var packet = next.getUpdatePacket();
            if (packet != null) {
                // Tinkers only refreshes model data on load when the Material key is present.
                if (!packet.getTag().contains("Material")) packet.getTag().putString("Material", MaterialId.UNKNOWN.toString());
                tracking.send(packet);
            }
        }
        level.playSound(null, pos, WAND_SOUND, SoundSource.BLOCKS, 1, 1);
        event.getEntity().displayClientMessage(Component.translatable(reverting ? "message.tc_t.arcane_anvil.reverted" : "message.tc_t.arcane_anvil.converted"), true);
    }

    private static <T extends Comparable<T>> BlockState copy(BlockState from, BlockState to, Property<T> property) {
        return to.hasProperty(property) ? to.setValue(property, from.getValue(property)) : to;
    }
}
