package com.kavya.lifttracker

import android.content.Context
import android.graphics.Bitmap
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.Image
import androidx.glance.ImageProvider
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.LinearProgressIndicator
import androidx.glance.appwidget.action.actionStartActivity
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.provideContent
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Column
import androidx.glance.layout.ContentScale
import androidx.glance.layout.Row
import androidx.glance.layout.RowScope
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.width
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider

private val WOrange = Color(0xFFFF4D2E)
private val WDim = Color(0xFF8E8E93)

class LiftWidget : GlanceAppWidget() {
    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val store = LiftStore(context)
        val snaps = Lift.values().map { store.snap(it) }
        val featured = store.lastLoggedLift()
        val main = snaps.first { it.lift == featured }
        val others = snaps.filter { it.lift != featured }
        val gauge = GaugeRenderer.render(main.best?.weight ?: 0f, main.target)
        provideContent { WidgetContent(main, others, gauge) }
    }
}

class LiftWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = LiftWidget()
}

@Composable
private fun WidgetContent(main: LiftSnap, others: List<LiftSnap>, gauge: Bitmap) {
    Column(
        modifier = GlanceModifier
            .fillMaxSize()
            .background(ColorProvider(Color(0xFF1C1C1E)))
            .cornerRadius(24.dp)
            .padding(12.dp)
            .clickable(actionStartActivity(MainActivity::class.java)),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Image(
            provider = ImageProvider(gauge),
            contentDescription = "Gauge",
            modifier = GlanceModifier.fillMaxWidth().defaultWeight(),
            contentScale = ContentScale.Fit
        )
        Text(
            main.lift.short,
            style = TextStyle(color = ColorProvider(WDim), fontSize = 11.sp, fontWeight = FontWeight.Bold)
        )
        Text(
            main.best?.label() ?: "No sets yet",
            style = TextStyle(color = ColorProvider(Color.White), fontSize = 18.sp, fontWeight = FontWeight.Bold)
        )
        Text(
            "TARGET: ${fmt(main.target)} kg",
            style = TextStyle(color = ColorProvider(WDim), fontSize = 11.sp)
        )
        Spacer(GlanceModifier.height(8.dp))
        Row(modifier = GlanceModifier.fillMaxWidth()) {
            others.forEachIndexed { i, s ->
                if (i > 0) Spacer(GlanceModifier.width(8.dp))
                MiniCard(s)
            }
        }
        Spacer(GlanceModifier.height(6.dp))
        Text(
            "TAP TO EXPAND",
            style = TextStyle(color = ColorProvider(WDim), fontSize = 9.sp)
        )
    }
}

@Composable
private fun RowScope.MiniCard(s: LiftSnap) {
    Column(
        modifier = GlanceModifier
            .defaultWeight()
            .background(ColorProvider(Color(0xFF2C2C2E)))
            .cornerRadius(12.dp)
            .padding(8.dp)
    ) {
        Text(
            s.lift.short,
            style = TextStyle(color = ColorProvider(WDim), fontSize = 10.sp, fontWeight = FontWeight.Bold)
        )
        Text(
            s.best?.label() ?: "—",
            style = TextStyle(color = ColorProvider(Color.White), fontSize = 14.sp, fontWeight = FontWeight.Bold)
        )
        Spacer(GlanceModifier.height(4.dp))
        LinearProgressIndicator(
            progress = s.frac,
            modifier = GlanceModifier.fillMaxWidth(),
            color = ColorProvider(WOrange),
            backgroundColor = ColorProvider(Color(0xFF48484A))
        )
    }
}
