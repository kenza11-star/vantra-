package vantra

import java.io.File
import kotlin.test.*

class LogicTest {
    @Test fun queue() {
        assertNull(nextIndex(2, 3, false, Repeat.Off, auto = true))
        assertEquals(0, nextIndex(2, 3, false, Repeat.All, auto = true))
        assertEquals(1, nextIndex(1, 3, false, Repeat.One, auto = true))
        assertNotEquals(1, nextIndex(1, 3, true, Repeat.Off, auto = false))
    }
    @Test fun names() = assertEquals("Camila" to "Shameless", Track(File("Camila - Shameless.mp3")).let { it.artist to it.title })
}
