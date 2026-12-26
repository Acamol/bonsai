package cafe.adriel.bonsai.core

import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

public class BoundedTreeWidthTest {
    @Test
    public fun shallowTreesFillTheViewport() {
        assertEquals(400.dp, boundedTreeWidth(400.dp, 2, 20.dp, 240.dp))
    }

    @Test
    public fun deepTreesProvideSpaceForIndentedRows() {
        assertEquals(640.dp, boundedTreeWidth(400.dp, 20, 20.dp, 240.dp))
    }

    @Test
    public fun invalidMinimumWidthsAreRejected() {
        assertFailsWith<IllegalArgumentException> { BonsaiStyle<String>(minimumScrollableNodeWidth = (-1).dp) }
        assertFailsWith<IllegalArgumentException> { BonsaiStyle<String>(minimumScrollableNodeWidth = Dp.Infinity) }
        assertFailsWith<IllegalArgumentException> { BonsaiStyle<String>(minimumScrollableNodeWidth = Dp.Unspecified) }
    }
}
