package za.co.neroland.nerocoasters.music;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

/**
 * What a ride plays on board.
 *
 * @param choice {@link #OWN}, {@link #OFF}, {@link #TUNE} and the seven after it, or {@link #SONG}
 * @param song   the one copied from a disk, kept while something else plays
 */
public record Music(int choice, Song song) {

    /** As the ride was built: silent, but a carousel plays its organ. */
    public static final int OWN = 0;
    public static final int OFF = 1;
    /** The first of the tunes of a Ride Speaker. */
    public static final int TUNE = 2;
    public static final int TUNES = 8;
    public static final int SONG = TUNE + TUNES;
    public static final int CHOICES = SONG + 1;

    public static final Music NONE = new Music(OWN, Song.NONE);

    public static final Codec<Music> CODEC = RecordCodecBuilder.create(i -> i.group(
            Codec.INT.optionalFieldOf("choice", OWN).forGetter(Music::choice),
            Song.CODEC.optionalFieldOf("song", Song.NONE).forGetter(Music::song))
            .apply(i, Music::new));

    public Music {
        choice = choice < 0 || choice >= CHOICES || choice == SONG && song.size() == 0 ? OWN : choice;
    }

    /** With another choice; the same when it cannot be. */
    public Music with(int next) {
        return next < 0 || next >= CHOICES || next == SONG && song.size() == 0 ? this : new Music(next, song);
    }

    /** With a song just copied, which plays from now on. */
    public Music with(Song next) {
        return new Music(SONG, next);
    }

    /** Whether it plays one of the tunes. */
    public boolean tune() {
        return choice >= TUNE && choice < SONG;
    }

    /** What clients have to know: a song only while it plays. */
    public Music heard() {
        return choice == SONG ? this : new Music(choice, Song.NONE);
    }
}
