/*
 * Copyright (C) 2025-2026 Flow | A-EDev
 *
 * This file is part of Flow (https://github.com/Flow-Tube/Flow).
 */

package io.github.aedev.flow.ui.components.shared

import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.toPath
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Matrix
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.graphics.shapes.RoundedPolygon

private const val ARTIST_SHAPE_POLYGON_COUNT = 9
private const val ARTIST_SHAPE_ROTATION_STEPS = 8
private const val ARTIST_SHAPE_ROTATION_DEGREES = 45

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
private val artistArtworkPolygons: List<RoundedPolygon> =
    listOf(
        MaterialShapes.Sunny,
        MaterialShapes.Cookie4Sided,
        MaterialShapes.Cookie6Sided,
        MaterialShapes.Cookie7Sided,
        MaterialShapes.Cookie9Sided,
        MaterialShapes.Cookie12Sided,
        MaterialShapes.Clover8Leaf,
        MaterialShapes.Puffy,
        MaterialShapes.Bun,
    )

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
private val artistArtworkShapeCache = arrayOfNulls<Shape>(ARTIST_SHAPE_POLYGON_COUNT * ARTIST_SHAPE_ROTATION_STEPS)

/** The polygon and rotation an artist seed deterministically selects, or null for the default shape. */
internal data class ArtistShapeChoice(
    val polygonIndex: Int,
    val rotationStep: Int,
)

internal fun artistShapeChoice(seed: String?): ArtistShapeChoice? {
    if (seed.isNullOrBlank()) return null
    val hash = seed.hashCode() and Int.MAX_VALUE
    return ArtistShapeChoice(
        polygonIndex = hash % ARTIST_SHAPE_POLYGON_COUNT,
        rotationStep = (hash / ARTIST_SHAPE_POLYGON_COUNT) % ARTIST_SHAPE_ROTATION_STEPS,
    )
}

/**
 * Every artist portrait wears a shape chosen from the seed, so an artist is recognisable as one
 * before the label is read while neighbouring artists do not all look alike. Artists without a
 * seed keep the original cookie shape; albums and playlists keep the theme's rounded rectangles.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun flowArtistShape(seed: String? = null): Shape {
    val choice = artistShapeChoice(seed) ?: return MaterialShapes.Cookie9Sided.toShape()
    val cacheIndex = choice.polygonIndex * ARTIST_SHAPE_ROTATION_STEPS + choice.rotationStep
    return artistArtworkShapeCache[cacheIndex]
        ?: run {
            val polygon = artistArtworkPolygons[choice.polygonIndex]
            val sourcePath = polygon.toPath(startAngle = choice.rotationStep * ARTIST_SHAPE_ROTATION_DEGREES)
            FittedPolygonShape(Path().apply { addPath(sourcePath) }.settled())
                .also { artistArtworkShapeCache[cacheIndex] = it }
        }
}

private fun Path.settled(): Path = apply { getBounds() }

private class FittedPolygonShape(
    private val sourcePath: Path,
) : Shape {
    private val sourceBounds = sourcePath.getBounds()

    override fun createOutline(
        size: Size,
        layoutDirection: LayoutDirection,
        density: Density,
    ): Outline {
        val path = Path().apply { addPath(sourcePath) }
        if (
            sourceBounds.width > 0f &&
            sourceBounds.height > 0f &&
            size.width > 0f &&
            size.height > 0f
        ) {
            val scale = minOf(size.width / sourceBounds.width, size.height / sourceBounds.height)
            path.translate(Offset(-sourceBounds.center.x, -sourceBounds.center.y))
            path.transform(Matrix().apply { scale(scale, scale) })
            path.translate(Offset(size.width / 2f, size.height / 2f))
        }
        return Outline.Generic(path.settled())
    }
}

/**
 * The shape behind a shuffle or radio action, distinct from both artists and collections.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun flowActionShape(): Shape = MaterialShapes.Cookie12Sided.toShape()
