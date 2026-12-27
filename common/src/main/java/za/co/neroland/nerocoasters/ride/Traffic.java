package za.co.neroland.nerocoasters.ride;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Predicate;

import za.co.neroland.nerocoasters.physics.RideForces;
import za.co.neroland.nerocoasters.physics.TrainMotion;
import za.co.neroland.nerocoasters.track.Mover;
import za.co.neroland.nerocoasters.track.Section;
import za.co.neroland.nerocoasters.track.TrackPath;

/**
 * All trains of one ride and the pieces of its track that move. A train never leaves a {@link Hold} before the track up
 * to the next one is clear, so two of them can never meet. Plain Java; the server steps it once a game tick.
 */
public final class Traffic {

    /** Ticks a train may stand where it should not before it counts as stuck. */
    private static final int STALL_TICKS = 60;
    private static final double THERE = 0.05;

    /** One train. */
    public static final class Train {
        private final int number;
        private final TrainMotion motion;
        /** The number of the hold it comes to next, or waits at. */
        private int next;
        private double stopAt;
        private TrainState state = TrainState.RUNNING;
        private int waited;
        private int still;
        /** Ticks since it left a station. */
        private int out;
        private boolean changed = true;

        private Train(int number, double at) {
            this.number = number;
            this.motion = new TrainMotion(at, 0);
        }

        public int number() {
            return number;
        }

        /** Read only: {@link Traffic} moves it. */
        public TrainMotion motion() {
            return motion;
        }

        /** Where it stops next, as far as is known yet. */
        public double stopAt() {
            return stopAt;
        }

        public TrainState state() {
            return state;
        }

        /** Ticks it has waited where it stands. */
        public int waited() {
            return waited;
        }

        /** Ticks it has stood where it should not. */
        public int still() {
            return still;
        }

        /** Ticks since it last left a station, those it stood on the way too. */
        public int out() {
            return out;
        }

        /** Whether the viewers have to be told, asked once. */
        public boolean takeChanged() {
            boolean was = changed;
            changed = false;
            return was;
        }

        private void become(TrainState to) {
            if (state != to) {
                state = to;
                changed = true;
            }
        }

        private void aim(double at) {
            if (stopAt != at) {
                stopAt = at;
                changed = true;
            }
        }
    }

    /** One piece of track that moves, and how far it is. */
    public static final class Moving {
        private final Mover mover;
        private int time;
        /** 1 out, -1 back, 0 at rest. */
        private int way;
        private boolean changed;

        private Moving(Mover mover) {
            this.mover = mover;
        }

        public Mover mover() {
            return mover;
        }

        /** Ticks it has moved, from 0 to {@link Mover#ticks()}. */
        public int time() {
            return time;
        }

        public int way() {
            return way;
        }

        /** Whether the viewers have to be told, asked once. */
        public boolean takeChanged() {
            boolean was = changed;
            changed = false;
            return was;
        }

        private void go(int to) {
            int wanted = to > 0 && time < mover.ticks() ? 1 : to < 0 && time > 0 ? -1 : 0;
            if (way != wanted) {
                way = wanted;
                changed = true;
            }
        }

        private void tick() {
            time += way;
            if (time <= 0 || time >= mover.ticks()) {
                go(way);
            }
        }
    }

    private final TrackPath track;
    private final RideForces forces;
    private final List<Hold> holds;
    private final List<Train> trains = new ArrayList<>();
    private final List<Moving> movers = new ArrayList<>();
    /** The train on each transfer track that is off the ride; null where there is none. */
    private final Train[] stored;
    /** The transfer tracks that are to take the next train that comes. */
    private final boolean[] wanted;

    /**
     * @param count how many trains the ride has; as many as fit are used
     * @param away  a bit for every piece of moving track that is a transfer track with one of them stored on it
     */
    public Traffic(RideTrack ride, int count, int away) {
        track = ride.path();
        forces = ride.forces();
        holds = ride.holds();
        for (Mover mover : track.movers()) {
            movers.add(new Moving(mover));
        }
        stored = new Train[movers.size()];
        wanted = new boolean[movers.size()];
        int number = 0;
        for (int i = 0; i < holds.size(); i++) {
            int mover = holds.get(i).mover();
            if (mover >= 0 && holds.get(i).kind() == Section.TRANSFER && (away >> mover & 1) != 0 && number < count - 1) {
                stored[mover] = place(number++, i);
                movers.get(mover).time = movers.get(mover).mover.ticks();
            }
        }
        // The first one in the first station, every other one a place further back.
        int station = 0;
        while (station < holds.size() - 1 && holds.get(station).kind() != Section.STATION) {
            station++;
        }
        int running = Math.min(count - number, ride.mostTrains());
        for (int k = 0; k < running && !holds.isEmpty(); k++) {
            Train train = place(number++, Math.floorMod(station - k, holds.size()));
            trains.add(train);
            arrive(train);
        }
    }

    private Train place(int number, int hold) {
        Train train = new Train(number, holds.get(hold).stop());
        train.next = hold;
        train.stopAt = holds.get(hold).stop();
        return train;
    }

    /** The trains on the ride. */
    public List<Train> trains() {
        return trains;
    }

    /** The trains that stand on a transfer track, off the ride. */
    public List<Train> away() {
        List<Train> out = new ArrayList<>();
        for (Train train : stored) {
            if (train != null) {
                out.add(train);
            }
        }
        return out;
    }

    /** What to save of them, see the constructor. */
    public int awayBits() {
        int bits = 0;
        for (int i = 0; i < stored.length; i++) {
            bits |= stored[i] != null ? 1 << i : 0;
        }
        return bits;
    }

    /** One entry for each of {@link TrackPath#movers()}. */
    public List<Moving> movers() {
        return movers;
    }

    /** How far a piece of moving track is, from 0 to 1. */
    public double phase(int mover) {
        Moving moving = movers.get(mover);
        return moving.mover.phase((double) moving.time / moving.mover.ticks());
    }

    /** How far each piece of moving track is with this train on it: a transfer track only moves the train it stores. */
    public double[] phases(Train train) {
        double[] out = new double[movers.size()];
        for (int i = 0; i < out.length; i++) {
            Moving moving = movers.get(i);
            if (moving.mover.kind() != Section.TRANSFER || train.state == TrainState.STORED || moving.way < 0) {
                out[i] = phase(i);
            }
        }
        return out;
    }

    /** Whether another train waits at the hold behind the one this train stands at. */
    public boolean pressed(Train train) {
        int behind = Math.floorMod(train.next - 1, holds.size());
        for (Train other : trains) {
            if (other.next == behind && other.state == TrainState.WAITING) {
                return true;
            }
        }
        return false;
    }

    /** The hold a train comes to next, or waits at. */
    public Hold hold(Train train) {
        return holds.get(train.next);
    }

    /** Sends a train out of a station; false when it is not in one or the track ahead is not clear. */
    public boolean send(Train train) {
        if (train.state != TrainState.BOARDING || !clear(train)) {
            return false;
        }
        leave(train);
        return true;
    }

    /** Whether a train could go on from the hold it waits at or comes to. */
    public boolean clear(Train train) {
        Hold to = holds.get((train.next + 1) % holds.size());
        if (to.mover() >= 0) {
            Moving moving = movers.get(to.mover());
            if (moving.way != 0 || to.kind().cuts() && moving.time != 0) {
                return false;
            }
        }
        return !taken(train.next, train);
    }

    /** Whether another train is between a hold and the end of the next one. */
    private boolean taken(int hold, Train but) {
        Hold from = holds.get(hold);
        Hold to = holds.get((hold + 1) % holds.size());
        double length = track.length();
        double block = to.stop() - from.stop();
        double end = (block > 0 ? block : block + length) + to.clear(forces) - to.stop();
        for (Train other : trains) {
            // Where its cars are, counted from the hold on.
            double lead = track.onTrack(other.motion.distance - from.stop());
            if (other != but && lead - forces.reach() - forces.spacing() / 2 < end) {
                return true;
            }
        }
        return false;
    }

    /** Asks a free transfer track to take the next empty train, or takes that back; false without a free one. */
    public boolean store() {
        for (int i = 0; i < wanted.length; i++) {
            if (wanted[i]) {
                wanted[i] = false;
                return true;
            }
        }
        for (Hold hold : holds) {
            if (hold.kind() == Section.TRANSFER && stored[hold.mover()] == null && trains.size() > 1) {
                wanted[hold.mover()] = true;
                return true;
            }
        }
        return false;
    }

    /** Whether a transfer track waits for a train to take. */
    public boolean storing() {
        for (boolean want : wanted) {
            if (want) {
                return true;
            }
        }
        return false;
    }

    /** Puts a stored train back on the ride; false without one, or while other trains are in its way. */
    public boolean bringBack() {
        for (int i = 0; i < stored.length; i++) {
            Train train = stored[i];
            if (train != null && movers.get(i).way == 0 && trains.size() < Hold.mostTrains(holds) && free(train.next)) {
                stored[i] = null;
                trains.add(train);
                train.become(TrainState.WAITING);
                movers.get(i).go(-1);
                return true;
            }
        }
        return false;
    }

    /** Whether nobody is at this hold or on the way to it. */
    private boolean free(int hold) {
        int before = Math.floorMod(hold - 1, holds.size());
        Train there = null;
        for (Train train : trains) {
            if (train.next == hold) {
                return false;
            }
            there = train.next == before ? train : there;
        }
        return !taken(before, there);
    }

    /**
     * One game tick.
     *
     * @param powered whether the ride has power
     * @param frozen  the trains that have to stay where they are for now, whatever they do
     * @param ridden  the trains with somebody in them
     */
    public void tick(boolean powered, Predicate<Train> frozen, Predicate<Train> ridden) {
        if (powered) {
            takeAway(ridden);
        }
        for (Moving moving : movers) {
            if (powered) {
                moving.tick();
            }
        }
        for (Train train : trains) {
            if (!frozen.test(train)) {
                tick(train, powered);
            }
        }
        // A piece that let its train out goes back for the next one.
        for (int i = 0; i < movers.size(); i++) {
            Moving moving = movers.get(i);
            if (moving.mover.kind().cuts() && moving.way == 0 && moving.time > 0 && empty(moving.mover)) {
                moving.go(-1);
            }
        }
    }

    private boolean empty(Mover mover) {
        for (Train train : trains) {
            // One that waits right beside the piece is not on it: it may wait for the very piece to come back.
            boolean waits = train.state == TrainState.WAITING || train.state == TrainState.BOARDING;
            double margin = waits ? 0 : forces.spacing() / 2;
            double lead = track.onTrack(train.motion.distance);
            double tail = lead - forces.reach();
            if (lead + margin >= mover.from() && tail - margin <= mover.to()) {
                return false;
            }
        }
        return true;
    }

    private void tick(Train train, boolean powered) {
        if (train.state == TrainState.BOARDING) {
            train.waited++;
            return;
        }
        train.out++;
        Hold hold = holds.get(train.next);
        if (train.state == TrainState.WAITING) {
            train.waited++;
            if (powered && done(train, hold) && clear(train)) {
                leave(train);
            }
            return;
        }
        if (!hold.always() && !(hold.kind() == Section.TRANSFER && wanted[hold.mover()]) && clear(train)) {
            // Nothing keeps it there: it may pass without stopping.
            train.next = (train.next + 1) % holds.size();
            aim(train);
        }
        train.motion.tick(track, forces, powered, train.stopAt);
        if (Math.abs(train.motion.speed) > THERE) {
            train.still = 0;
            train.become(TrainState.RUNNING);
            return;
        }
        if (Math.abs(train.motion.distance - train.stopAt) < THERE) {
            arrive(train);
            return;
        }
        train.still++;
        if (train.still > STALL_TICKS / forces.pace()) {
            train.become(powered ? TrainState.STALLED : TrainState.NO_POWER);
        }
    }

    private void arrive(Train train) {
        Hold hold = holds.get(train.next);
        train.motion.speed = 0;
        train.waited = 0;
        train.still = 0;
        train.become(hold.kind() == Section.STATION ? TrainState.BOARDING : TrainState.WAITING);
        if (hold.kind().cuts()) {
            movers.get(hold.mover()).go(1);
        }
    }

    /** Whether what a train waits for besides the track ahead has happened. */
    private boolean done(Train train, Hold hold) {
        if (hold.kind() == Section.PAUSE) {
            return train.waited >= 20 * track.settingAt(hold.to() - 1);
        }
        if (hold.kind().cuts()) {
            Moving moving = movers.get(hold.mover());
            return moving.way == 0 && moving.time > 0;
        }
        return hold.kind() != Section.TRANSFER || movers.get(hold.mover()).way == 0;
    }

    /** Takes an empty train that stands on a transfer track off the ride where that was asked for. */
    private void takeAway(Predicate<Train> ridden) {
        for (Train train : trains) {
            int mover = holds.get(train.next).mover();
            if (mover >= 0 && wanted[mover] && train.state == TrainState.WAITING && trains.size() > 1
                    && movers.get(mover).way == 0 && !ridden.test(train)) {
                trains.remove(train);
                stored[mover] = train;
                wanted[mover] = false;
                train.become(TrainState.STORED);
                movers.get(mover).go(1);
                return;
            }
        }
    }

    private void leave(Train train) {
        train.out = train.state == TrainState.BOARDING ? 0 : train.out;
        train.next = (train.next + 1) % holds.size();
        train.waited = 0;
        aim(train);
        train.become(TrainState.RUNNING);
    }

    private void aim(Train train) {
        double stop = holds.get(train.next).stop();
        double laps = Math.ceil((train.motion.distance - stop - 0.5) / track.length());
        double at = stop + laps * track.length();
        train.aim(at - train.motion.distance < 0.5 ? at + track.length() : at);
    }
}
