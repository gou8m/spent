package app.spent.ui.components

import android.content.Context
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import app.spent.R
import java.util.concurrent.ConcurrentHashMap

/**
 * The website's icon set (Lucide), drawn natively. `res/raw/lucide_icons.txt` holds one
 * "name|path" line per icon the website can show, so a category's icon looks the same in the app.
 */
object LucideIcons {
    private val paths = ConcurrentHashMap<String, String>()
    private val vectors = ConcurrentHashMap<String, ImageVector>()

    fun load(context: Context) {
        if (paths.isNotEmpty()) return
        context.resources.openRawResource(R.raw.lucide_icons).bufferedReader().useLines { lines ->
            lines.forEach { line ->
                val bar = line.indexOf('|')
                if (bar > 0) paths[line.substring(0, bar)] = line.substring(bar + 1)
            }
        }
    }

    fun vector(name: String, strokeWidth: Float = 2f): ImageVector {
        val key = "$name@$strokeWidth"
        return vectors.getOrPut(key) {
            val data = paths[name] ?: paths["circle"] ?: "M12 12m-9 0a9 9 0 1 0 18 0a9 9 0 1 0 -18 0"
            ImageVector.Builder(name = name, defaultWidth = 24.dp, defaultHeight = 24.dp, viewportWidth = 24f, viewportHeight = 24f).addPath(
                pathData = PathParser().parsePathString(data).toNodes(),
                stroke = SolidColor(Color.Black),
                strokeLineWidth = strokeWidth,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round,
            ).build()
        }
    }
}

@Composable
fun LucideIcon(name: String, modifier: Modifier = Modifier, size: Dp = 22.dp, tint: Color, strokeWidth: Float = 2f) {
    val vector = remember(name, strokeWidth) { LucideIcons.vector(name, strokeWidth) }
    Icon(imageVector = vector, contentDescription = null, modifier = modifier.size(size), tint = tint)
}
