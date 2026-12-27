package za.co.neroland.nerocoasters;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

/** The scaffold's smoke test: the mod id every manifest, registry and channel name is built from. */
class NeroCoastersCommonTest {

    @Test
    void modIdIsNerocoasters() {
        assertEquals("nerocoasters", NeroCoastersCommon.MOD_ID);
    }
}
