package za.co.neroland.nerocoasters.menu;

/**
 * What a Ride Designer's screen and its menu tell each other: the numbers of the synced values and of the buttons. A
 * value marked "two" takes two slots (see {@link Halves}), because one slot only carries 16 bits.
 */
public final class DesignerData {

    /** The ride's id, two; 0 without a ride. The screen draws the track from what {@code ClientRides} knows of it. */
    public static final int RIDE = 0;
    /** Bits, see the {@code FLAG_} values. */
    public static final int FLAGS = 2;
    public static final int NODES = 3;
    public static final int CARS = 4;
    /** A {@link za.co.neroland.nerocoasters.ride.CartState} by its number. */
    public static final int CART = 5;
    /** Blocks still to be laid, and blocks the whole ride takes; two each. */
    public static final int LEFT = 6;
    public static final int WHOLE = 8;
    /** What the plan (or the build) still takes and what is in stock, two each: nodes, track, supports. */
    public static final int NEED_NODES = 10;
    public static final int NEED_TRACK = 12;
    public static final int NEED_SUPPORTS = 14;
    public static final int HAVE_NODES = 16;
    public static final int HAVE_TRACK = 18;
    public static final int HAVE_SUPPORTS = 20;
    /** Tenths, 0 to 100. */
    public static final int EXCITEMENT = 22;
    public static final int INTENSITY = 23;
    public static final int NAUSEA = 24;
    /** Blocks. */
    public static final int LENGTH = 25;
    public static final int HEIGHT = 26;
    /** Tenths of a block a second. */
    public static final int TOP_SPEED = 27;
    /** Tenths of a rider's weight. */
    public static final int MOST_SEAT = 28;
    public static final int LEAST_SEAT = 29;
    public static final int MOST_SIDE = 30;
    /** Seconds a ride takes. */
    public static final int SECONDS = 31;
    /** A {@link za.co.neroland.nerocoasters.design.Problem} by its number, and the node it is nearest to, from 1. */
    public static final int PROBLEM = 32;
    public static final int PROBLEM_NODE = 33;
    /** What the problem amounts to, in tenths, where it has a number. */
    public static final int PROBLEM_VALUE = 34;
    /** The card chosen: a {@link za.co.neroland.nerocoasters.design.Part}, its size, and 1 when it goes left. */
    public static final int PART = 35;
    public static final int SIZE = 36;
    public static final int LEFTWARDS = 37;
    /** The node being adjusted, from 0, and its settings as in {@link NodeMenu}. */
    public static final int NODE = 38;
    public static final int NODE_STEERED = 39;
    public static final int NODE_YAW = 40;
    public static final int NODE_PITCH = 41;
    public static final int NODE_LEANING = 42;
    public static final int NODE_LEAN = 43;
    public static final int NODE_SECTION = 44;
    /** The speed a train reaches the plan's end with, in tenths of a block a second. */
    public static final int END_SPEED = 45;
    /** Seconds until the build is done at the pace it is going; two. */
    public static final int TIME_LEFT = 46;
    /** The {@link za.co.neroland.nerocoasters.ride.Family} by its number. */
    public static final int FAMILY = 48;
    /** The paint of the track, the supports and the cars, as in {@link za.co.neroland.nerocoasters.ride.Livery}. */
    public static final int PAINT = 49;
    /** The number the picked node's section works with; 0 for a section without one. */
    public static final int NODE_SETTING = 52;
    /** How many trains the plan's ride has. */
    public static final int TRAINS = 53;
    /** The most trains that can run on it at once. */
    public static final int MOST_TRAINS = 54;
    /** Hundredths of Earth's gravity. */
    public static final int GRAVITY = 55;
    public static final int COUNT = 56;

    /** The viewer may change this ride. */
    public static final int FLAG_EDITABLE = 1;
    /** There is a plan that differs from what stands. */
    public static final int FLAG_PLAN = 2;
    public static final int FLAG_CLOSED = 4;
    public static final int FLAG_SUPPORTS = 8;
    public static final int FLAG_UNDO = 16;
    public static final int FLAG_REDO = 32;
    /** The build is under way (or waiting). */
    public static final int FLAG_BUILDING = 64;
    /** A Builder Cart is docked or at work. */
    public static final int FLAG_CART = 128;
    public static final int FLAG_REPAIRS = 256;
    /** The viewer is in creative mode: nothing costs anything, and "finish at once" works. */
    public static final int FLAG_CREATIVE = 512;
    /** Something of the ride is broken. */
    public static final int FLAG_BROKEN = 1024;
    /** The numbers are being worked out again. */
    public static final int FLAG_WORKING = 2048;
    /** The ride was tested and a train comes round. */
    public static final int FLAG_RIDEABLE = 4096;
    /** The viewer may run this ride, which lets them start repairs. */
    public static final int FLAG_RUNNABLE = 8192;

    public static final int BUTTON_ADD = 0;
    public static final int BUTTON_UNDO = 1;
    public static final int BUTTON_REDO = 2;
    /** Takes the last part off again. */
    public static final int BUTTON_REMOVE_LAST = 3;
    /** Throws the plan away; what stands stays. */
    public static final int BUTTON_DISCARD = 4;
    public static final int BUTTON_TEST = 5;
    public static final int BUTTON_SUPPORTS = 6;
    public static final int BUTTON_BUILD = 7;
    /** Stops a build; the finished track stays. */
    public static final int BUTTON_STOP = 8;
    /** Creative only. */
    public static final int BUTTON_FINISH_NOW = 9;
    public static final int BUTTON_REPAIRS = 10;
    public static final int BUTTON_FEWER_CARS = 11;
    public static final int BUTTON_MORE_CARS = 12;
    public static final int BUTTON_SIDE = 13;
    /** The size that suits the speed the train arrives with. */
    public static final int BUTTON_FIT = 14;
    /** Takes the Builder Cart back into the inventory. */
    public static final int BUTTON_TAKE_CART = 15;
    /** A new plan with only a station, in front of the designer. */
    public static final int BUTTON_NEW = 16;
    public static final int BUTTON_FEWER_TRAINS = 17;
    public static final int BUTTON_MORE_TRAINS = 18;
    /** From here, one button for each {@link #SIZE_STEPS}. */
    public static final int BUTTON_SIZE = 20;
    public static final int[] SIZE_STEPS = {-5, -1, 1, 5};
    /** From here, one button for each {@link za.co.neroland.nerocoasters.design.Part}. */
    public static final int BUTTON_PART = 30;
    /** From here, one button for each ready-made ride in {@code design.Presets}. */
    public static final int BUTTON_PRESET = 60;
    public static final int BUTTON_NODE_BEFORE = 80;
    public static final int BUTTON_NODE_AFTER = 81;
    /** Puts a node halfway to the next one. */
    public static final int BUTTON_NODE_INSERT = 82;
    public static final int BUTTON_NODE_DELETE = 83;
    /** Six buttons: east, west, up, down, south, north; one block each. */
    public static final int BUTTON_MOVE = 84;
    /** Writes the plan on the blueprint in the slot, and puts the plan of that blueprint in. */
    public static final int BUTTON_SAVE = 90;
    public static final int BUTTON_LOAD = 91;
    /** Asks for the plan's share code. */
    public static final int BUTTON_COPY = 92;
    /** Turn the whole ride a quarter about the start of its station. */
    public static final int BUTTON_TURN_LEFT = 93;
    public static final int BUTTON_TURN_RIGHT = 94;
    /** From here, {@link NodeMenu}'s own buttons for the node being adjusted. */
    public static final int BUTTON_NODE = 100;
    /** From here, one button for each {@link za.co.neroland.nerocoasters.ride.Family}. */
    public static final int BUTTON_FAMILY = 150;
    /** From here, every paint for the track, then for the supports, then for the cars. */
    public static final int BUTTON_PAINT = 160;
    /** The whole ride one block east, west, up, down, south, north, then as many buttons for {@link #FAR} blocks. */
    public static final int BUTTON_SHIFT = 211;
    public static final int BUTTON_SHIFT_FAR = 217;
    public static final int FAR = 10;
    /** Older Minecraft sends a button as one byte, so none is above this. */
    public static final int LAST_BUTTON = 255;

    private DesignerData() {
    }
}
