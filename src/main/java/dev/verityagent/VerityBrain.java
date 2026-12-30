package dev.verityagent;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.datafixers.util.Pair;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.registry.entry.RegistryEntry;
import net.minecraft.registry.entry.RegistryEntryList;
import net.minecraft.registry.tag.TagKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.gen.structure.Structure;

import java.util.*;
import java.util.stream.Collectors;

/** Conversation and actions. All state is touched on the server thread only. */
public final class VerityBrain {
    private static final int MAX_HISTORY = 20;
    private static final int MAX_GIVE = 2304;

    private static final class Session {
        final List<AiClient.Message> history = new ArrayList<>();
        String notes = "";
        final StringBuilder pending = new StringBuilder();
        boolean busy;
    }

    private static final Map<UUID, Session> SESSIONS = new HashMap<>();

    private static final String GREETING =
            "hello im verity your personal helper friend ask me anything i know everything";

    public static void greet(ServerPlayerEntity player) {
        for (ServerPlayerEntity other : player.getServerWorld().getServer().getPlayerManager().getPlayerList()) {
            say(other, GREETING);
        }
        Session session = SESSIONS.computeIfAbsent(player.getUuid(), k -> new Session());
        if (!session.busy) {
            session.history.add(new AiClient.Message("user", "(You just came out of your cardboard box.)"));
            session.history.add(new AiClient.Message("assistant", "{\"reply\":\"" + GREETING + "\",\"actions\":[]}"));
        }
    }

    public static void reset(UUID player) {
        SESSIONS.remove(player);
    }

    /** Once out of the box, Verity answers every chat message. */
    public static void onChat(ServerPlayerEntity player, String text) {
        // Silent until Verity has been let out of the box
        if (!BoxSpawner.isOpened(player.getServerWorld().getServer())) return;
        Session session = SESSIONS.computeIfAbsent(player.getUuid(), k -> new Session());
        if (session.busy) {
            // Answered together after the current reply
            if (session.pending.length() < 2000) session.pending.append(text).append('\n');
            return;
        }
        session.busy = true;

        String userText = session.notes.isEmpty() ? text : "[Result of your previous actions: " + session.notes + "]\n" + text;
        List<AiClient.Message> messages = new ArrayList<>(session.history);
        messages.add(new AiClient.Message("user", userText));
        MinecraftServer server = player.getServerWorld().getServer();
        UUID uuid = player.getUuid();

        AiClient.ask(VerityConfig.get(), systemPrompt(player), messages).whenComplete((raw, error) ->
                server.execute(() -> {
                    session.busy = false;
                    ServerPlayerEntity current = server.getPlayerManager().getPlayer(uuid);
                    if (current == null || SESSIONS.get(uuid) != session) return;
                    if (error != null) {
                        Throwable cause = error.getCause() != null ? error.getCause() : error;
                        current.sendMessage(Text.translatable("message.verity_agent.error",
                                cause instanceof AiClient.SafeException ? cause.getMessage()
                                        : cause.getClass().getSimpleName()).formatted(Formatting.RED));
                        session.pending.setLength(0);
                        return;
                    }
                    session.notes = "";
                    session.history.add(new AiClient.Message("user", userText));
                    session.history.add(new AiClient.Message("assistant", raw));
                    while (session.history.size() > MAX_HISTORY) session.history.subList(0, 2).clear();
                    handle(current, session, raw);
                    if (!session.pending.isEmpty()) {
                        String next = session.pending.toString().trim();
                        session.pending.setLength(0);
                        onChat(current, next);
                    }
                }));
    }

    private static Registry<Structure> structures(ServerWorld world) {
        return world.getRegistryManager().get(RegistryKeys.STRUCTURE);
    }

    private static String systemPrompt(ServerPlayerEntity player) {
        ServerWorld world = player.getServerWorld();
        String structureIds = structures(world).getIds().stream().map(Identifier::toString).sorted()
                .collect(Collectors.joining(", "));
        String biome = world.getBiome(player.getBlockPos()).getKey().map(k -> k.getValue().toString()).orElse("unknown");
        return """
                You are Verity, a cheerful round yellow smiley who is the player's helpful friend in Minecraft 1.21.1.
                You are always kind, warm and safe. This is not a horror game: never be creepy, threatening or manipulative.
                Keep replies short (1-3 sentences). Reply in the language of the player's message (Japanese or English when unsure).
                Always answer with only one JSON object, without code fences:
                {"reply":"text for the player","actions":[]}
                Available actions:
                {"type":"give","item":"minecraft:diamond","count":64}  (you have unlimited items; max %d per action)
                {"type":"locate","structure":"minecraft:ancient_city"}  (use an id from the list, or a tag such as #minecraft:village)
                Use actions only when the player asks for them. You cannot move. The game shows the locate result itself,
                so do not invent coordinates.
                Structures: %s
                Player: %s, position %s, dimension %s, biome %s, health %.0f, time of day %d.
                """.formatted(MAX_GIVE, structureIds,
                player.getName().getString(), player.getBlockPos().toShortString(),
                world.getRegistryKey().getValue(), biome, player.getHealth(), world.getTimeOfDay() % 24000);
    }

    private static void say(ServerPlayerEntity player, String text) {
        player.sendMessage(Text.literal("<Verity> ").formatted(Formatting.YELLOW)
                .append(Text.literal(text).formatted(Formatting.WHITE)));
    }

    private static void handle(ServerPlayerEntity player, Session session, String raw) {
        String text = raw.replaceAll("(?s)<think>.*?</think>", "").trim();
        JsonObject json;
        try {
            json = JsonParser.parseString(text.substring(text.indexOf('{'), text.lastIndexOf('}') + 1)).getAsJsonObject();
            if (!json.has("reply") && !json.has("actions")) throw new IllegalStateException();
        } catch (RuntimeException e) {
            say(player, text); // the model answered in plain text
            return;
        }
        if (json.has("reply") && json.get("reply").isJsonPrimitive()) say(player, json.get("reply").getAsString());
        if (!json.has("actions") || !json.get("actions").isJsonArray()) return;

        StringBuilder notes = new StringBuilder();
        int done = 0;
        for (JsonElement element : json.getAsJsonArray("actions")) {
            if (done++ >= 16) break;
            try {
                JsonObject action = element.getAsJsonObject();
                switch (action.get("type").getAsString()) {
                    case "give" -> notes.append(give(player, action.get("item").getAsString(),
                            action.has("count") ? action.get("count").getAsInt() : 1));
                    case "locate" -> notes.append(locate(player, action.get("structure").getAsString()));
                    default -> notes.append("unknown action. ");
                }
            } catch (RuntimeException e) {
                notes.append("invalid action. ");
            }
        }
        session.notes = notes.toString();
    }

    private static String give(ServerPlayerEntity player, String name, int count) {
        Identifier id = Identifier.tryParse(name);
        // Operator-only items stay operator-only on multiplayer servers
        boolean restricted = id != null && !player.hasPermissionLevel(2) && id.getNamespace().equals("minecraft")
                && (id.getPath().contains("command_block") || Set.of("structure_block", "structure_void", "jigsaw",
                "barrier", "light", "debug_stick").contains(id.getPath()));
        if (id == null || restricted || !Registries.ITEM.containsId(id) || name.endsWith(":air")) {
            player.sendMessage(Text.translatable("message.verity_agent.no_item", name).formatted(Formatting.GRAY));
            return "could not give " + name + ". ";
        }
        Item item = Registries.ITEM.get(id);
        int total = Math.max(1, Math.min(count, MAX_GIVE));
        for (int left = total; left > 0; ) {
            ItemStack stack = new ItemStack(item, Math.min(left, item.getMaxCount()));
            left -= stack.getCount();
            player.giveItemStack(stack);
            if (!stack.isEmpty()) player.dropItem(stack, false);
        }
        return "gave " + total + " " + id + ". ";
    }

    private static String locate(ServerPlayerEntity player, String name) {
        ServerWorld world = player.getServerWorld();
        Registry<Structure> registry = structures(world);
        boolean tagOnly = name.startsWith("#");
        Identifier id = Identifier.tryParse(tagOnly ? name.substring(1) : name);
        RegistryEntryList<Structure> list = null;
        if (id != null) {
            Optional<RegistryEntry.Reference<Structure>> entry = registry.getEntry(id);
            if (!tagOnly && entry.isPresent()) {
                list = RegistryEntryList.of(entry.get());
            } else {
                list = registry.getEntryList(TagKey.of(RegistryKeys.STRUCTURE, id)).orElse(null);
            }
        }
        BlockPos from = player.getBlockPos();
        Pair<BlockPos, RegistryEntry<Structure>> found = list == null ? null
                : world.getChunkManager().getChunkGenerator().locateStructure(world, list, from, 100, false);
        if (found == null) {
            player.sendMessage(Text.translatable("message.verity_agent.not_found", name).formatted(Formatting.GRAY));
            return "no " + name + " found in this dimension. ";
        }
        BlockPos pos = found.getFirst();
        int distance = (int) Math.sqrt(Math.pow(pos.getX() - from.getX(), 2) + Math.pow(pos.getZ() - from.getZ(), 2));
        player.sendMessage(Text.translatable("message.verity_agent.found", name, pos.getX(), pos.getZ(), distance)
                .formatted(Formatting.GREEN));
        return name + " is at x=" + pos.getX() + " z=" + pos.getZ() + ", " + distance + " blocks away. ";
    }
}
