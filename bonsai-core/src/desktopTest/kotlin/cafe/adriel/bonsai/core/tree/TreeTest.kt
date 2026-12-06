package cafe.adriel.bonsai.core.tree

import androidx.compose.runtime.AbstractApplier
import androidx.compose.runtime.BroadcastFrameClock
import androidx.compose.runtime.Composition
import androidx.compose.runtime.Recomposer
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.snapshots.Snapshot
import cafe.adriel.bonsai.core.node.Branch
import cafe.adriel.bonsai.core.node.Leaf
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertSame
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
public class TreeTest {
    @Test
    public fun updatedContentKeepsNodeIdentityAndSelection(): Unit = runTest {
        val clock = BroadcastFrameClock()
        val recomposer = Recomposer(coroutineContext)
        val runner = launch(clock) { recomposer.runRecomposeAndApplyChanges() }
        val composition = Composition(NoOpApplier(), recomposer)
        val value = mutableStateOf("before")
        lateinit var tree: Tree<String>
        try {
            composition.setContent {
                tree = Tree {
                    Branch(value.value, name = "branch-${value.value}")
                    Leaf(value.value, name = "leaf-${value.value}")
                }
            }
            val originals = tree.nodes.toList()
            tree.selectNode(originals.last())
            recompose(clock)
            value.value = "after"
            recompose(clock)
            assertEquals(listOf("after", "after"), tree.nodes.map { it.content })
            assertEquals(listOf("branch-after", "leaf-after"), tree.nodes.map { it.name })
            originals.zip(tree.nodes).forEach { (before, after) -> assertSame(before, after) }
            assertTrue(tree.nodes.last().isSelected)
        } finally {
            composition.dispose()
            recomposer.close()
            runner.cancelAndJoin()
        }
    }

    @Test
    public fun disposingParentDisposesTreeComposition(): Unit = runTest {
        val recomposer = Recomposer(coroutineContext)
        val composition = Composition(NoOpApplier(), recomposer)
        lateinit var tree: Tree<String>
        try {
            composition.setContent { tree = Tree { Leaf("retained") } }
            assertEquals(1, tree.nodes.size)
            composition.dispose()
            assertTrue(tree.nodes.isEmpty())
        } finally {
            composition.dispose()
            recomposer.close()
        }
    }

    @Test
    public fun initialExpansionOnlyOpensTheRequestedDepth(): Unit = runTest {
        val recomposer = Recomposer(coroutineContext)
        val composition = Composition(NoOpApplier(), recomposer)
        lateinit var tree: Tree<String>
        try {
            composition.setContent {
                tree = Tree(initiallyExpanded = true, expandMaxDepth = 0) {
                    Branch("root") { Branch("nested") { Leaf("hidden") } }
                }
            }
            assertEquals(listOf("root", "nested"), tree.nodes.map { it.content })
        } finally {
            composition.dispose()
            recomposer.close()
        }
    }

    private fun TestScope.recompose(clock: BroadcastFrameClock) {
        Snapshot.sendApplyNotifications()
        runCurrent()
        clock.sendFrame(testScheduler.currentTime * 1_000_000 + 1)
        runCurrent()
    }

    private class NoOpApplier : AbstractApplier<Unit>(Unit) {
        override fun insertTopDown(index: Int, instance: Unit) = Unit
        override fun insertBottomUp(index: Int, instance: Unit) = Unit
        override fun remove(index: Int, count: Int) = Unit
        override fun move(from: Int, to: Int, count: Int) = Unit
        override fun onClear() = Unit
    }
}
