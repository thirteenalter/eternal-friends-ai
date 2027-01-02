package com.thirteenalter.eternalfriends;

import com.mojang.logging.LogUtils;
import com.thirteenalter.eternalfriends.core.BondLedger;
import java.io.IOException;
import java.nio.channels.FileChannel;
import java.nio.file.FileAlreadyExistsException;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.nio.file.StandardOpenOption;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtIo;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.storage.LevelResource;
import org.jetbrains.annotations.Nullable;
import org.slf4j.Logger;

/** The server thread owns the Overworld covenant ledger. */
public final class CovenantData extends SavedData {
    private static final Logger LOGGER = LogUtils.getLogger();
    private static final String ID = "eternalfriends_covenants";
    private static final String SCHEMA = "SchemaVersion";
    private static final int CURRENT_SCHEMA = 2;
    private static final String CREDENTIALS = "Credentials";
    private static final String BONDS = "Bonds";
    private static final String DIMENSIONS = "Dimensions";

    private final Path file;
    @Nullable
    private BondLedger ledger;
    private Map<UUID, ResourceLocation> dimensions;

    private CovenantData(Path file, @Nullable BondLedger ledger) {
        this(file, ledger, Map.of());
    }

    private CovenantData(Path file, @Nullable BondLedger ledger, Map<UUID, ResourceLocation> dimensions) {
        this.file = file;
        this.ledger = ledger;
        this.dimensions = dimensions;
    }

    public static CovenantData get(MinecraftServer server) {
        Path file = server.getWorldPath(LevelResource.ROOT).resolve("data").resolve(ID + ".dat");
        return server.overworld().getDataStorage().computeIfAbsent(
                new Factory<>(() -> createIfMissing(file), (tag, lookup) -> load(file, tag)), ID);
    }

    static CovenantData createIfMissing(Path file) {
        // DimensionDataStorage also calls this factory after a failed read.
        if (!Files.notExists(file, LinkOption.NOFOLLOW_LINKS)
                || !Files.notExists(boundMarker(file), LinkOption.NOFOLLOW_LINKS)) {
            LOGGER.error("Covenants disabled because the world ledger {} is unreadable or missing", file);
            return new CovenantData(file, null);
        }
        return new CovenantData(file, new BondLedger());
    }

    static CovenantData load(Path file, CompoundTag tag) {
        var ledger = new BondLedger();
        var dimensions = new HashMap<UUID, ResourceLocation>();
        try {
            int schema = tag.getInt(SCHEMA);
            if (tag.contains(SCHEMA) && (!tag.contains(SCHEMA, Tag.TAG_INT) || schema < 1 || schema > CURRENT_SCHEMA)) {
                throw new IllegalArgumentException("Unsupported covenant schema");
            }
            if (!tag.contains(CREDENTIALS, Tag.TAG_COMPOUND) || !tag.contains(BONDS, Tag.TAG_COMPOUND)) {
                throw new IllegalArgumentException("Missing or invalid covenant tables");
            }
            CompoundTag credentials = tag.getCompound(CREDENTIALS);
            for (String key : credentials.getAllKeys()) {
                ledger.issue(readOwner(credentials, key), credentials.getUUID(key));
            }
            CompoundTag bonds = tag.getCompound(BONDS);
            for (String key : bonds.getAllKeys()) {
                if (!ledger.bind(readOwner(bonds, key), bonds.getUUID(key))) {
                    throw new IllegalArgumentException("Duplicate companion or missing owner credential");
                }
            }
            if (schema == CURRENT_SCHEMA) {
                if (!tag.contains(DIMENSIONS, Tag.TAG_COMPOUND)) {
                    throw new IllegalArgumentException("Missing covenant dimension table");
                }
                CompoundTag origins = tag.getCompound(DIMENSIONS);
                for (String key : origins.getAllKeys()) {
                    UUID owner = readOwner(bonds, key);
                    String value = origins.getString(key);
                    ResourceLocation dimension = ResourceLocation.tryParse(value);
                    if (!origins.contains(key, Tag.TAG_STRING) || dimension == null || !dimension.toString().equals(value)) {
                        throw new IllegalArgumentException("Invalid covenant dimension");
                    }
                    dimensions.put(owner, dimension);
                }
            }
            if (!bonds.isEmpty()) {
                markBoundWorld(file);
            }
        } catch (IllegalArgumentException e) {
            LOGGER.error("Covenants disabled because {} is invalid ({})", file, e.getMessage());
            return new CovenantData(file, null);
        } catch (IOException e) {
            LOGGER.error("Covenants disabled because the bound world marker for {} could not be written", file, e);
            return new CovenantData(file, null);
        }
        return new CovenantData(file, ledger, Map.copyOf(dimensions));
    }

    private static UUID readOwner(CompoundTag table, String key) {
        if (!table.hasUUID(key) || key.length() != 36) {
            throw new IllegalArgumentException("Invalid covenant owner or UUID value");
        }
        UUID owner = UUID.fromString(key);
        if (!owner.toString().equals(key)) {
            throw new IllegalArgumentException("Noncanonical covenant owner UUID");
        }
        return owner;
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider lookup) {
        if (ledger == null) {
            throw new IllegalStateException("Cannot save an unavailable covenant ledger");
        }
        return encode(tag, ledger, dimensions);
    }

    private static CompoundTag encode(CompoundTag tag, BondLedger ledger, Map<UUID, ResourceLocation> dimensions) {
        var credentials = new CompoundTag();
        ledger.credentials().forEach((owner, token) -> credentials.putUUID(owner.toString(), token));
        var bonds = new CompoundTag();
        ledger.bonds().forEach((owner, companion) -> bonds.putUUID(owner.toString(), companion));
        var origins = new CompoundTag();
        dimensions.forEach((owner, dimension) -> origins.putString(owner.toString(), dimension.toString()));
        tag.putInt(SCHEMA, CURRENT_SCHEMA);
        tag.put(CREDENTIALS, credentials);
        tag.put(BONDS, bonds);
        tag.put(DIMENSIONS, origins);
        return tag;
    }

    private boolean commit(BondLedger staged, Map<UUID, ResourceLocation> stagedDimensions) {
        var root = new CompoundTag();
        root.put("data", encode(new CompoundTag(), staged, stagedDimensions));
        NbtUtils.addCurrentDataVersion(root);
        try {
            // Do not queue SavedData's asynchronous writer. A summon publishes the entity only
            // after this reservation has been written to the same file the next server will read.
            write(root);
        } catch (IOException e) {
            ledger = null;
            LOGGER.error("Covenants disabled after a write failure for {}", file, e);
            return false;
        }
        ledger = staged;
        dimensions = Map.copyOf(stagedDimensions);
        return true;
    }

    private void write(CompoundTag root) throws IOException {
        // Keep this temporary file outside the naming pattern used by NeoForge's
        // asynchronous SavedData cleanup, which can still be running after load.
        Path pending = Files.createTempFile(file.getParent(), "." + ID + "-", ".tmp");
        try {
            NbtIo.writeCompressed(root, pending);
            try (FileChannel channel = FileChannel.open(pending, StandardOpenOption.WRITE)) {
                channel.force(true);
            }
            Files.move(pending, file, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
        } catch (IOException e) {
            try {
                Files.deleteIfExists(pending);
            } catch (IOException cleanup) {
                e.addSuppressed(cleanup);
            }
            throw e;
        }
    }

    private static Path boundMarker(Path file) {
        return file.resolveSibling(file.getFileName() + ".bound");
    }

    private static void markBoundWorld(Path file) throws IOException {
        Path marker = boundMarker(file);
        try {
            Files.createFile(marker);
        } catch (FileAlreadyExistsException e) {
            if (!Files.isRegularFile(marker, LinkOption.NOFOLLOW_LINKS)) {
                throw e;
            }
        }
    }

    public boolean available() {
        return ledger != null;
    }

    public @Nullable UUID credential(UUID owner) {
        return ledger == null ? null : ledger.credential(owner);
    }

    public boolean authorized(UUID owner, UUID token) {
        return ledger != null && ledger.authorized(owner, token);
    }

    boolean issue(UUID owner, UUID token) {
        if (ledger == null) {
            return false;
        }
        BondLedger staged = ledger.copy();
        staged.issue(owner, token);
        return commit(staged, dimensions);
    }

    public @Nullable UUID companion(UUID owner) {
        return ledger == null ? null : ledger.companion(owner);
    }

    boolean reserve(UUID owner, UUID companion, ResourceLocation dimension) {
        if (ledger == null) {
            return false;
        }
        BondLedger staged = ledger.copy();
        if (!staged.bind(owner, companion)) {
            return false;
        }
        try {
            // A credential file already exists before the first reservation. Keep the marker
            // even after a normal spawn rejection so a later lost ledger fails closed.
            markBoundWorld(file);
        } catch (IOException e) {
            ledger = null;
            LOGGER.error("Covenants disabled after a bound world marker write failure for {}", file, e);
            return false;
        }
        var stagedDimensions = new HashMap<>(dimensions);
        stagedDimensions.put(owner, dimension);
        return commit(staged, stagedDimensions);
    }

    boolean releaseRejectedSpawn(UUID owner, UUID companion) {
        if (ledger == null) {
            return false;
        }
        BondLedger staged = ledger.copy();
        if (!staged.release(owner, companion)) {
            return false;
        }
        var stagedDimensions = new HashMap<>(dimensions);
        stagedDimensions.remove(owner);
        return commit(staged, stagedDimensions);
    }

    public @Nullable Companion loaded(MinecraftServer server, UUID owner) {
        UUID id = companion(owner);
        if (id == null) {
            return null;
        }
        Companion found = null;
        ResourceLocation dimension = dimensions.get(owner);
        for (var level : server.getAllLevels()) {
            Entity entity = level.getEntity(id);
            if (entity == null) {
                continue;
            }
            if (found != null || !(entity instanceof Companion companion) || !owner.equals(companion.ownerId())
                    || (dimension != null && !dimension.equals(level.dimension().location()))) {
                return null;
            }
            found = companion;
        }
        return found;
    }
}
