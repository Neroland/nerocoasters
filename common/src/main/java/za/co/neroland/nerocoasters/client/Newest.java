package za.co.neroland.nerocoasters.client;

import java.util.concurrent.CompletableFuture;
import java.util.function.BiFunction;

import org.jetbrains.annotations.Nullable;

/**
 * Slow work done in the background, one piece at a time. Of what is asked for meanwhile only the newest is kept, so
 * asking often never holds a result back.
 */
final class Newest<I, O> {

    private final BiFunction<I, O, O> work;
    private O last;
    private @Nullable I waiting;
    private @Nullable CompletableFuture<O> running;

    /** @param work makes the next result out of what was asked and the result before */
    Newest(O first, BiFunction<I, O, O> work) {
        this.last = first;
        this.work = work;
    }

    void ask(I in) {
        waiting = in;
        start();
    }

    /** A result that was not there last time, or null. Work that failed leaves the result as it was. */
    @Nullable O poll() {
        if (running == null || !running.isDone()) {
            return null;
        }
        boolean failed = running.isCompletedExceptionally();
        if (!failed) {
            last = running.join();
        }
        running = null;
        start();
        return failed ? null : last;
    }

    private void start() {
        if (running == null && waiting != null) {
            I in = waiting;
            O before = last;
            waiting = null;
            running = CompletableFuture.supplyAsync(() -> work.apply(in, before));
        }
    }
}
