package ru.aequicor.uikit.chat

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.IntSize
import kotlin.test.*

class ImageEditingTest {
    @Test fun imageEditingDoesNotMutateOriginalOrLoseUndo() {
        val initial = ImageEditDocument(IntSize(80, 50), ImageDescription(listOf(
            ImageMark(24, 19, "keep"), ImageMark(61, 46, "outside"),
        )))
        var history = ImageEditHistory(initial)
        history = history.commit(history.current.crop(IntRect(10, 5, 60, 40)))
        assertEquals(ImageMark(14, 14, "keep"), history.current.description.marks.single())
        history = history.commit(history.current.rotateRight())
        assertEquals(IntSize(35, 50), history.current.size)
        assertEquals(ImageMark(20, 14, "keep"), history.current.description.marks.single())
        assertEquals(ImageMark(41, 29, "keep"), history.current.description.resized(IntSize(35, 50), IntSize(70, 100)).single())
        assertEquals(initial, history.undo().undo().current)
        assertEquals(history.current, history.undo().redo().current)
        val stroke = ImageEditAnnotation.Brush(listOf(Offset(1f, 1f)), Color.Black, 1f)
        assertFalse(history.undo().commit(history.undo().current.annotate(stroke)).canRedo)
        assertEquals(2, initial.description.marks.size)
        assertEquals(IntSize(80, 50), initial.size)
    }

    @Test fun cropNeverEscapesBoundsForAnyAspectOrTinyImages() {
        for (dimensions in listOf(IntSize(1, 1), IntSize(47, 175), IntSize(800, 500))) {
            for (aspect in ImageCropAspect.entries) {
                val centered = aspect.centered(dimensions)
                val next = aspect.fromDrag(Offset.Zero, Offset(9f, 70f), dimensions)
                for (rect in listOf(centered, next, aspect.resize(next, Offset(1f, 1f), Offset(111f, 22f), dimensions))) {
                    assertTrue(rect.left >= 0 && rect.top >= 0)
                    assertTrue(rect.width > 0 && rect.height > 0)
                    assertTrue(rect.right <= dimensions.width && rect.bottom <= dimensions.height)
                }
            }
        }
    }

    @Test fun rotatingAnnotationLayerAndReturningToOriginalRestoresTheTransform() {
        val first = ImageEditDocument(IntSize(80, 45), ImageDescription(listOf(ImageMark(10, 9, "a"))))
        val rotated = first.rotateRight().rotateRight().rotateRight().rotateRight()
        assertEquals(first.size, rotated.size)
        assertEquals(first.description, rotated.description)
        assertEquals(0, rotated.fromOriginal.turns)
        assertEquals(0f, rotated.fromOriginal.origin.getDistance())
    }
}
