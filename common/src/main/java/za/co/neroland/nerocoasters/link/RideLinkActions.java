package za.co.neroland.nerocoasters.link;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.LongSupplier;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;

import org.jetbrains.annotations.Nullable;

import za.co.neroland.nerolandcore.link.LinkActionHandler;
import za.co.neroland.nerolandcore.link.LinkActionResult;
import za.co.neroland.nerolandcore.link.LinkActionResult.Error;

import za.co.neroland.nerocoasters.park.RideHandles;
import za.co.neroland.nerocoasters.park.RideView;

/**
 * Opens and closes a ride from the companion app, for its owner and its operators while they are on the server. Being an
 * operator of the server counts for nothing here, and a ride that is not theirs answers like one that does not exist.
 * A repeated {@code requestId} gets its first answer again and does nothing. The windows and the answers are memory.
 */
final class RideLinkActions implements LinkActionHandler {

    static final int PER_MINUTE = 6;
    static final long REMEMBERED_FOR = 5 * 60_000L;
    private static final int LONGEST_REQUEST_ID = 64;
    private static final int MOST_REMEMBERED = 1024;

    private record Request(UUID player, String id) {
    }

    private record Answer(LinkActionResult result, long at) {
    }

    private final RideLinkSource source;
    private final LongSupplier clock;
    private final Map<UUID, Deque<Long>> windows = new HashMap<>();
    private final Map<Request, Answer> answers = new HashMap<>();

    RideLinkActions(RideLinkSource source, LongSupplier clock) {
        this.source = source;
        this.clock = clock;
    }

    @Override
    public String moduleId() {
        return RideLinkModule.MODULE_ID;
    }

    @Override
    public List<String> actionIds() {
        return RideLinkModule.ACTIONS;
    }

    @Override
    public synchronized LinkActionResult execute(UUID player, String action, JsonObject params) {
        if (player == null || !RideLinkModule.ACTIONS.contains(action)) {
            return LinkActionResult.error(Error.VALIDATION, "unknown action");
        }
        if (!source.enabled()) {
            return LinkActionResult.error(Error.ACTION_DISABLED, "switched off on this server");
        }
        long now = clock.getAsLong();
        answers.values().removeIf(answer -> now - answer.at() >= REMEMBERED_FOR);
        windows.values().removeIf(window -> now - window.peekLast() >= 60_000);
        String id = string(params, "requestId");
        if (id != null && (id.isEmpty() || id.length() > LONGEST_REQUEST_ID)) {
            return LinkActionResult.error(Error.VALIDATION, "bad requestId");
        }
        Request request = id == null ? null : new Request(player, id);
        Answer before = request == null ? null : answers.get(request);
        if (before != null) {
            return before.result();
        }
        if (!allows(player, now)) {
            return LinkActionResult.error(Error.ACTION_DISABLED, "too many requests");
        }
        LinkActionResult result = run(player, RideLinkModule.ACTION_OPEN.equals(action), params);
        if (request != null && answers.size() < MOST_REMEMBERED) {
            answers.put(request, new Answer(result, now));
        }
        return result;
    }

    private LinkActionResult run(UUID player, boolean open, JsonObject params) {
        String handle = string(params, RideLinkModule.PARAM_RIDE);
        if (!RideHandles.wellFormed(handle)) {
            return LinkActionResult.error(Error.VALIDATION, "ride handle required");
        }
        if (!source.online(player)) {
            return LinkActionResult.error(Error.PLAYER_OFFLINE_REQUIRED, "join the server first");
        }
        RideView ride = RideHandles.find(source.rides().stream().filter(r -> r.runBy(player)).toList(), handle);
        if (ride == null || !source.setOpen(player, ride, open)) {
            return LinkActionResult.error(Error.NOT_OWNER, "not your ride");
        }
        JsonObject state = new JsonObject();
        state.addProperty("ride", handle);
        state.addProperty("open", open);
        return LinkActionResult.ok(state);
    }

    private boolean allows(UUID player, long now) {
        Deque<Long> window = windows.computeIfAbsent(player, p -> new ArrayDeque<>());
        while (!window.isEmpty() && now - window.peekFirst() >= 60_000) {
            window.pollFirst();
        }
        if (window.size() >= PER_MINUTE) {
            return false;
        }
        window.addLast(now);
        return true;
    }

    synchronized void forget(UUID player) {
        windows.remove(player);
        answers.keySet().removeIf(request -> request.player().equals(player));
    }

    synchronized void clear() {
        windows.clear();
        answers.clear();
    }

    /** Whether it remembers {@code player}. */
    synchronized boolean mentions(UUID player) {
        return windows.containsKey(player) || answers.keySet().stream().anyMatch(r -> r.player().equals(player));
    }

    private static @Nullable String string(@Nullable JsonObject params, String key) {
        JsonElement value = params == null ? null : params.get(key);
        return value != null && value.isJsonPrimitive() && value.getAsJsonPrimitive().isString() ? value.getAsString() : null;
    }
}
