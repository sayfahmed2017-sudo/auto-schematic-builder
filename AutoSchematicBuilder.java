package local.autoschematic;

import com.mojang.brigadier.arguments.StringArgumentType;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandManager;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

import java.io.BufferedInputStream;
import java.io.DataInputStream;
import java.io.EOFException;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.zip.GZIPInputStream;

/** Client-side schematic placer. It uses ordinary inventory and block-use packets. */
public final class AutoSchematicBuilder implements ClientModInitializer {
    private static final int PLACEMENT_INTERVAL_TICKS = 4;
    private static BuildJob job;
    private static int tickCounter;

    @Override
    public void onInitializeClient() {
        ClientCommandRegistrationCallback.EVENT.register((dispatcher, registryAccess) -> dispatcher.register(
            ClientCommandManager.literal("autobuild")
                .then(ClientCommandManager.literal("load")
                    .then(ClientCommandManager.argument("file", StringArgumentType.greedyString())
                        .executes(context -> load(Minecraft.getInstance(),
                            StringArgumentType.getString(context, "file")))))
                .then(ClientCommandManager.literal("start")
                    .executes(context -> start(Minecraft.getInstance())))
                .then(ClientCommandManager.literal("stop")
                    .executes(context -> stop(Minecraft.getInstance())))
        ));

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            if (job == null || !job.running || client.player == null || client.level == null || client.gameMode == null) return;
            if (++tickCounter < PLACEMENT_INTERVAL_TICKS) return;
            tickCounter = 0;
            placeNext(client);
        });
    }

    private static int load(Minecraft client, String fileName) {
        if (client.player == null) return 0;
        String cleanName = Path.of(fileName).getFileName().toString();
        if (!cleanName.toLowerCase().endsWith(".schem")) cleanName += ".schem";
        Path directory = client.gameDirectory.toPath().resolve("schematics");
        Path file = directory.resolve(cleanName).normalize();
        if (!file.getParent().equals(directory.normalize())) {
            tell(client, "Use a file name from .minecraft/schematics.");
            return 0;
        }
        try {
            Files.createDirectories(directory);
            List<BuildBlock> blocks = SpongeSchematic.read(file);
            job = new BuildJob(blocks);
            tell(client, "Loaded " + blocks.size() + " non-air blocks from " + cleanName + ". Use /autobuild start.");
            return 1;
        } catch (Exception e) {
            tell(client, "Could not load schematic: " + safeMessage(e));
            return 0;
        }
    }

    private static int start(Minecraft client) {
        if (client.player == null) return 0;
        if (job == null) {
            tell(client, "Load a .schem first: /autobuild load <file>");
            return 0;
        }
        if (job.blocks.isEmpty()) {
            tell(client, "This schematic has no placeable blocks.");
            return 0;
        }
        if (job.anchor == null) {
            Direction facing = client.player.getDirection();
            if (!facing.getAxis().isHorizontal()) facing = Direction.SOUTH;
            job.anchor = client.player.blockPosition().relative(facing);
        }
        job.running = true;
        tell(client, "Building from " + job.anchor.toShortString() + ". Keep the needed blocks in your hotbar and stay near the build.");
        return 1;
    }

    private static int stop(Minecraft client) {
        if (job != null) job.running = false;
        tell(client, "Auto build paused. Use /autobuild start to resume, or load another schematic.");
        return 1;
    }

    private static void placeNext(Minecraft client) {
        while (job.cursor < job.blocks.size()) {
            BuildBlock entry = job.blocks.get(job.cursor);
            BlockPos target = job.anchor.offset(entry.x, entry.y, entry.z);
            if (client.level.getBlockState(target).is(entry.block)) {
                job.cursor++;
                continue;
            }
            if (client.player.blockPosition().distToCenterSqr(target) > 25.0) {
                job.running = false;
                tell(client, "Paused: move within 5 blocks of the next position, then use /autobuild start.");
                return;
            }

            int slot = findHotbarSlot(client, entry.block);
            if (slot < 0) {
                job.running = false;
                tell(client, "Paused: put " + BuiltInRegistries.BLOCK.getKey(entry.block) + " in your hotbar, then use /autobuild start.");
                return;
            }
            var inventory = client.player.getInventory();
            inventory.selected = slot;

            PlacementFace placement = findPlacementFace(client, target);
            if (placement == null) {
                job.cursor++;
                continue;
            }
            BlockHitResult hit = new BlockHitResult(placement.hit, placement.face, placement.support, false);
            client.gameMode.interactBlock(client.player, InteractionHand.MAIN_HAND, hit);
            job.cursor++;
            return;
        }

        job.running = false;
        tell(client, "Build finished. Some positions may remain if the server refused a placement.");
    }

    private static int findHotbarSlot(Minecraft client, Block block) {
        var item = block.asItem();
        if (item == net.minecraft.world.item.Items.AIR) return -1;
        for (int slot = 0; slot < 9; slot++) {
            ItemStack stack = client.player.getInventory().getItem(slot);
            if (!stack.isEmpty() && stack.is(item)) return slot;
        }
        return -1;
    }

    private static PlacementFace findPlacementFace(Minecraft client, BlockPos target) {
        for (Direction face : Direction.values()) {
            BlockPos support = target.relative(face);
            if (client.level.getBlockState(support).isAir()) continue;
            Vec3 hit = Vec3.atCenterOf(support).add(
                face.getStepX() * 0.5, face.getStepY() * 0.5, face.getStepZ() * 0.5);
            return new PlacementFace(support, face.getOpposite(), hit);
        }
        return null;
    }

    private static void tell(Minecraft client, String message) {
        if (client.player != null) client.player.displayClientMessage(Component.literal("[AutoBuild] " + message), false);
    }

    private static String safeMessage(Exception e) {
        String message = e.getMessage();
        return message == null ? e.getClass().getSimpleName() : message;
    }

    private record BuildBlock(int x, int y, int z, Block block) { }
    private record PlacementFace(BlockPos support, Direction face, Vec3 hit) { }

    private static final class BuildJob {
        private final List<BuildBlock> blocks;
        private int cursor;
        private BlockPos anchor;
        private boolean running;

        private BuildJob(List<BuildBlock> blocks) { this.blocks = blocks; }
    }

    /** Reads compressed or uncompressed Sponge v2/v3 schematic NBT. */
    private static final class SpongeSchematic {
        private static final int MAX_VOLUME = 2_000_000;

        @SuppressWarnings("unchecked")
        static List<BuildBlock> read(Path file) throws IOException {
            if (!Files.isRegularFile(file)) throw new IOException("File not found in .minecraft/schematics");
            Object root;
            try (InputStream raw = new BufferedInputStream(Files.newInputStream(file))) {
                raw.mark(2);
                int first = raw.read();
                int second = raw.read();
                raw.reset();
                InputStream decoded = first == 0x1f && second == 0x8b ? new GZIPInputStream(raw) : raw;
                try (DataInputStream in = new DataInputStream(decoded)) {
                    int type = in.readUnsignedByte();
                    if (type != 10) throw new IOException("Root NBT tag is not a compound");
                    in.readUTF();
                    root = readTag(in, type, 0);
                }
            }

            Map<String, Object> map = (Map<String, Object>) root;
            int width = number(map.get("Width"));
            int height = number(map.get("Height"));
            int length = number(map.get("Length"));
            long volumeLong = (long) width * height * length;
            if (width < 1 || height < 1 || length < 1 || volumeLong > MAX_VOLUME)
                throw new IOException("Invalid or oversized schematic dimensions");
            int volume = (int) volumeLong;

            Map<String, Object> blocks = map.get("Blocks") instanceof Map<?, ?> b ? (Map<String, Object>) b : map;
            Map<String, Object> palette = (Map<String, Object>) blocks.get("Palette");
            byte[] data = (byte[]) blocks.get("Data");
            if (data == null) data = (byte[]) map.get("BlockData");
            if (palette == null || data == null) throw new IOException("Missing Sponge Palette or BlockData");

            String[] names = new String[palette.size()];
            for (Map.Entry<String, Object> entry : palette.entrySet()) {
                int id = number(entry.getValue());
                if (id >= 0 && id < names.length) names[id] = entry.getKey();
            }

            List<BuildBlock> result = new ArrayList<>();
            int offset = 0;
            for (int index = 0; index < volume; index++) {
                VarInt decoded = readVarInt(data, offset);
                offset = decoded.nextOffset;
                if (decoded.value < 0 || decoded.value >= names.length || names[decoded.value] == null)
                    throw new IOException("Invalid block palette entry");
                String stateName = names[decoded.value];
                int properties = stateName.indexOf('[');
                if (properties >= 0) stateName = stateName.substring(0, properties);
                ResourceLocation id = ResourceLocation.tryParse(stateName);
                if (id == null) continue;
                Block block = BuiltInRegistries.BLOCK.getValue(id);
                if (block == Blocks.AIR || block == Blocks.CAVE_AIR || block == Blocks.VOID_AIR) continue;
                int x = index % width;
                int z = (index / width) % length;
                int y = index / (width * length);
                result.add(new BuildBlock(x, y, z, block));
            }
            return result;
        }

        private static int number(Object value) throws IOException {
            if (value instanceof Number n) return n.intValue();
            throw new IOException("Schematic is missing a numeric dimension or palette value");
        }

        private static VarInt readVarInt(byte[] bytes, int offset) throws IOException {
            int result = 0;
            for (int shift = 0; shift < 35; shift += 7) {
                if (offset >= bytes.length) throw new EOFException("BlockData ended early");
                int next = bytes[offset++] & 0xff;
                result |= (next & 0x7f) << shift;
                if ((next & 0x80) == 0) return new VarInt(result, offset);
            }
            throw new IOException("Invalid block palette varint");
        }

        private record VarInt(int value, int nextOffset) { }

        private static Object readTag(DataInputStream in, int type, int depth) throws IOException {
            if (depth > 64) throw new IOException("NBT nesting limit exceeded");
            return switch (type) {
                case 1 -> in.readByte();
                case 2 -> in.readShort();
                case 3 -> in.readInt();
                case 4 -> in.readLong();
                case 5 -> in.readFloat();
                case 6 -> in.readDouble();
                case 7 -> { int n = checkedLength(in.readInt()); byte[] a = new byte[n]; in.readFully(a); yield a; }
                case 8 -> in.readUTF();
                case 9 -> {
                    int childType = in.readUnsignedByte(); int n = checkedLength(in.readInt());
                    List<Object> list = new ArrayList<>(n);
                    for (int i = 0; i < n; i++) list.add(readTag(in, childType, depth + 1));
                    yield list;
                }
                case 10 -> {
                    Map<String, Object> compound = new java.util.HashMap<>();
                    for (;;) {
                        int childType = in.readUnsignedByte();
                        if (childType == 0) break;
                        String name = in.readUTF();
                        compound.put(name, readTag(in, childType, depth + 1));
                    }
                    yield compound;
                }
                case 11 -> { int n = checkedLength(in.readInt()); int[] a = new int[n]; for (int i = 0; i < n; i++) a[i] = in.readInt(); yield a; }
                case 12 -> { int n = checkedLength(in.readInt()); long[] a = new long[n]; for (int i = 0; i < n; i++) a[i] = in.readLong(); yield a; }
                default -> throw new IOException("Unknown NBT tag type " + type);
            };
        }

        private static int checkedLength(int length) throws IOException {
            if (length < 0 || length > MAX_VOLUME * 16) throw new IOException("NBT array is too large");
            return length;
        }
    }
}
