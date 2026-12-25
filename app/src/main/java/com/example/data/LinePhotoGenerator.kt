package com.example.data

import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.core.content.FileProvider
import androidx.core.content.res.ResourcesCompat
import com.example.R
import java.io.File
import java.io.FileOutputStream

object LinePhotoGenerator {

    private val catHexColors = mapOf(
        "GJ" to Color.parseColor("#DC2626"),
        "DB" to Color.parseColor("#2563EB"),
        "S" to Color.parseColor("#16A34A"),
        "TIMES" to Color.parseColor("#7C3AED"),
        "ET" to Color.parseColor("#EA580C"),
        "MITR" to Color.parseColor("#0D9488")
    )

    private val wingPalette = listOf(
        Color.parseColor("#1D4ED8"),
        Color.parseColor("#15803D"),
        Color.parseColor("#B45309"),
        Color.parseColor("#7E22CE"),
        Color.parseColor("#BE123C"),
        Color.parseColor("#0F766E")
    )

    private sealed class RowItem {
        data class BuildingTitle(val text: String) : RowItem()
        data class WingBand(val text: String, val color: Int) : RowItem()
        data class TotalRow(val label: String, val counts: List<Int>) : RowItem()
        data class HouseRow(val house: String, val papers: List<String>) : RowItem()
    }

    fun generateBitmap(
        context: Context,
        db: AppDatabase,
        lineName: String,
        targetBuildingId: String? // null = full line
    ): Bitmap {
        val entries = db.paperEntries.filter {
            it.lineName == lineName && (targetBuildingId == null || it.buildingId == targetBuildingId)
        }
        val activeAll = BusinessLogic.computeActiveHouseMap(entries)
        val building = targetBuildingId?.let { id -> db.buildings.firstOrNull { it.buildingId == id } }
        val title = if (targetBuildingId == null) lineName else (building?.buildingName ?: "")

        fun countsFor(list: List<ActiveHousePapers>): List<Int> {
            return AppConstants.PAPER_CATEGORIES.map { cat -> list.count { cat in it.papers } }
        }

        val rows = mutableListOf<RowItem>()
        if (targetBuildingId == null) {
            rows.add(RowItem.TotalRow("કુલ ચાલુ પેપર:", countsFor(activeAll)))
        }

        val bldgIds = activeAll.map { it.buildingId }.distinct().sortedBy { bid ->
            (db.buildings.firstOrNull { it.buildingId == bid }?.buildingName
                ?: activeAll.firstOrNull { it.buildingId == bid }?.buildingName.orEmpty()).lowercase()
        }

        for (bid in bldgIds) {
            val hs = activeAll.filter { it.buildingId == bid }
            val pl = db.buildings.firstOrNull { it.buildingId == bid }
            val nm = pl?.buildingName ?: hs.firstOrNull()?.buildingName.orEmpty()
            val prefix = when (pl?.type) {
                "society" -> "[S] "
                "shop" -> "[SH] "
                else -> ""
            }
            rows.add(RowItem.BuildingTitle("$prefix$nm"))

            val wings = hs.map { BusinessLogic.wingOfHouse(it.houseNumber) }.distinct().sorted()
            if (wings.size > 1 || wings.firstOrNull()?.isNotEmpty() == true) {
                rows.add(RowItem.TotalRow("બધી વિંગ કુલ:", countsFor(hs)))
            }
            wings.forEachIndexed { wi, w ->
                val wh = hs.filter { BusinessLogic.wingOfHouse(it.houseNumber) == w }
                if (wings.size > 1 || w.isNotEmpty()) {
                    rows.add(
                        RowItem.WingBand(
                            text = if (w.isNotEmpty()) "WING $w" else "વિંગ વગર",
                            color = wingPalette[wi % wingPalette.size]
                        )
                    )
                }
                wh.forEach { h ->
                    rows.add(RowItem.HouseRow(h.houseNumber, h.papers))
                }
                rows.add(
                    RowItem.TotalRow(
                        label = if (w.isNotEmpty()) "WING $w કુલ:" else "કુલ:",
                        counts = countsFor(wh)
                    )
                )
            }
        }

        val width = 1000
        val rowHeight = 50
        val headerHeight = 108
        val bottomPad = 36
        val height = (headerHeight + 48 + rows.size * rowHeight + bottomPad).coerceAtLeast(240)

        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        val gujFont = ResourcesCompat.getFont(context, R.font.noto_sans_gujarati) ?: Typeface.DEFAULT
        val boldFont = Typeface.create(gujFont, Typeface.BOLD)

        val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        // White background
        canvas.drawColor(Color.WHITE)

        // Header bar
        paint.color = Color.parseColor("#0F4C81")
        canvas.drawRect(0f, 0f, width.toFloat(), headerHeight.toFloat(), paint)

        paint.typeface = boldFont
        paint.color = Color.WHITE
        paint.textSize = 36f
        canvas.drawText("${title.uppercase()}  ·  ${BusinessLogic.todayDisplay()}", 28f, 56f, paint)

        if (targetBuildingId != null) {
            paint.textSize = 23f
            paint.color = Color.parseColor("#DBEAFE")
            canvas.drawText(lineName, 28f, 88f, paint)
        } else {
            paint.textSize = 21f
            paint.color = Color.parseColor("#FCD34D")
            canvas.drawText("PREET NEWS PAPER · કુલ ઘર: ${activeAll.size}", 28f, 88f, paint)
        }

        var y = headerHeight + 52f
        if (rows.isEmpty()) {
            paint.color = Color.parseColor("#64748B")
            paint.textSize = 28f
            canvas.drawText("કોઈ ચાલુ પેપર નથી", 28f, y, paint)
            return bitmap
        }

        for (r in rows) {
            when (r) {
                is RowItem.BuildingTitle -> {
                    paint.color = Color.parseColor("#0F4C81")
                    paint.textSize = 32f
                    paint.typeface = boldFont
                    canvas.drawText(r.text, 28f, y, paint)
                }

                is RowItem.WingBand -> {
                    paint.color = r.color
                    canvas.drawRect(0f, y - 34f, width.toFloat(), y + 12f, paint)
                    paint.color = Color.WHITE
                    paint.textSize = 28f
                    paint.typeface = boldFont
                    canvas.drawText(r.text, 28f, y, paint)
                }

                is RowItem.TotalRow -> {
                    paint.color = Color.parseColor("#F8FAFC")
                    canvas.drawRect(12f, y - 30f, (width - 12).toFloat(), y + 12f, paint)
                    var x = 28f
                    paint.color = Color.parseColor("#475569")
                    paint.textSize = 22f
                    paint.typeface = boldFont
                    canvas.drawText(r.label, x, y, paint)
                    x += paint.measureText(r.label) + 18f

                    paint.textSize = 25f
                    AppConstants.PAPER_CATEGORIES.forEachIndexed { i, cat ->
                        val txt = "$cat ${r.counts[i]}"
                        paint.color = catHexColors[cat] ?: Color.BLACK
                        canvas.drawText(txt, x, y, paint)
                        x += paint.measureText(txt) + 22f
                    }
                }

                is RowItem.HouseRow -> {
                    paint.color = Color.parseColor("#0F172A")
                    paint.textSize = 29f
                    paint.typeface = boldFont
                    canvas.drawText(r.house, 44f, y, paint)

                    var x = 250f
                    paint.textSize = 27f
                    r.papers.forEach { p ->
                        paint.color = catHexColors[p] ?: Color.BLACK
                        canvas.drawText(p, x, y, paint)
                        x += paint.measureText(p) + 26f
                    }
                    paint.color = Color.parseColor("#E2E8F0")
                    paint.strokeWidth = 1f
                    canvas.drawLine(36f, y + 12f, (width - 36).toFloat(), y + 12f, paint)
                }
            }
            y += rowHeight
        }

        return bitmap
    }

    fun shareBitmap(context: Context, bitmap: Bitmap, title: String = "લાઇન લિસ્ટ") {
        val dir = File(context.cacheDir, "shared_images")
        dir.mkdirs()
        val file = File(dir, "preet_line_list.png")
        FileOutputStream(file).use { out ->
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
        }
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = "image/png"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_TEXT, title)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(shareIntent, title))
    }

    fun saveBitmapToGallery(context: Context, bitmap: Bitmap, fileName: String): Boolean {
        return try {
            val values = ContentValues().apply {
                put(MediaStore.Images.Media.DISPLAY_NAME, "$fileName.png")
                put(MediaStore.Images.Media.MIME_TYPE, "image/png")
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    put(
                        MediaStore.Images.Media.RELATIVE_PATH,
                        "${Environment.DIRECTORY_PICTURES}/PreetNewsPaper"
                    )
                    put(MediaStore.Images.Media.IS_PENDING, 1)
                }
            }
            val resolver = context.contentResolver
            val uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
                ?: return false
            resolver.openOutputStream(uri)?.use { out ->
                bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                values.clear()
                values.put(MediaStore.Images.Media.IS_PENDING, 0)
                resolver.update(uri, values, null, null)
            }
            true
        } catch (_: Exception) {
            false
        }
    }
}
