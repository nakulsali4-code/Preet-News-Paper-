package com.example.data

import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.core.content.FileProvider
import androidx.core.content.res.ResourcesCompat
import com.example.R
import java.io.File
import java.io.FileOutputStream

data class GeneratedLinePhoto(
    val id: String,
    val title: String,
    val bitmap: Bitmap
)

object LinePhotoGenerator {

    private val catHexColors = mapOf(
        "GJ" to Color.parseColor("#111827"), // Black
        "DB" to Color.parseColor("#2563EB"), // Blue
        "S" to Color.parseColor("#DC2626"),  // Red
        "TIMES" to Color.parseColor("#7C3AED"),
        "ET" to Color.parseColor("#EA580C"),
        "MITR" to Color.parseColor("#0D9488")
    )

    private val wingPalette = listOf(
        Color.parseColor("#1D4ED8"), // Blue
        Color.parseColor("#15803D"), // Green
        Color.parseColor("#B45309"), // Amber
        Color.parseColor("#7E22CE"), // Purple
        Color.parseColor("#BE123C"), // Rose
        Color.parseColor("#0F766E")  // Teal
    )

    // Full tinted background colors matching each wing
    private val wingBgPalette = listOf(
        Color.parseColor("#DBEAFE"), // Light Blue
        Color.parseColor("#DCFCE7"), // Light Green
        Color.parseColor("#FEF3C7"), // Light Amber
        Color.parseColor("#F3E8FF"), // Light Purple
        Color.parseColor("#FFE4E6"), // Light Rose
        Color.parseColor("#CCFBF1")  // Light Teal
    )

    private val wingZebraPalette = listOf(
        Color.parseColor("#EFF6FF"),
        Color.parseColor("#F0FDF4"),
        Color.parseColor("#FFFBEB"),
        Color.parseColor("#FAF5FF"),
        Color.parseColor("#FFF1F2"),
        Color.parseColor("#F0FDFA")
    )

    private sealed class PhotoBlock(val height: Float) {
        data class BuildingBox(val name: String) : PhotoBlock(66f)
        data class WingBand(val text: String, val color: Int, val bgColor: Int) : PhotoBlock(46f)
        data class HouseTableHeader(val firstColLabel: String = "મકાન નં.", val bgColor: Int = Color.parseColor("#E2E8F0")) : PhotoBlock(42f)
        data class HouseRow(
            val house: String,
            val papers: List<String>,
            val bgColor: Int,
            val frameColor: Int? = null
        ) : PhotoBlock(46f)
        data class TotalTable(
            val title: String,
            val items: List<Pair<String, Int>>,
            val grandStyle: Boolean,
            val sectionBgColor: Int? = null
        ) : PhotoBlock(if (grandStyle) 134f else 116f)
        data class Gap(val size: Float, val bgColor: Int? = null) : PhotoBlock(size)
    }

    private fun centeredBaseline(top: Float, boxH: Float, paint: Paint): Float {
        val fm = paint.fontMetrics
        return top + (boxH - (fm.ascent + fm.descent)) / 2f
    }

    private fun activeCategoryCounts(list: List<ActiveHousePapers>): List<Pair<String, Int>> {
        return AppConstants.PAPER_CATEGORIES.mapNotNull { cat ->
            val count = list.count { cat in it.papers }
            if (count > 0) cat to count else null
        }
    }

    /**
     * When targetBuildingId is null (full line), generates SEPARATE Bitmap photos —
     * one per building, one per society, and one per shop (never merged into one image).
     */
    fun generatePhotos(
        context: Context,
        db: AppDatabase,
        lineName: String,
        targetBuildingId: String?
    ): List<GeneratedLinePhoto> {
        if (targetBuildingId != null) {
            val pl = db.buildings.firstOrNull { it.buildingId == targetBuildingId }
            val prefix = when (pl?.type) {
                "society" -> "🏘️ "
                "shop" -> "🏪 "
                else -> "🏢 "
            }
            val title = if (pl != null) "$prefix${pl.buildingName}" else lineName
            return listOf(
                GeneratedLinePhoto(
                    id = targetBuildingId,
                    title = title,
                    bitmap = generateBitmap(context, db, lineName, targetBuildingId)
                )
            )
        }

        val lineEntries = db.paperEntries.filter { it.lineName == lineName }
        val preserveIds = BusinessLogic.preserveOrderBuildingIds(db)
        val activeAll = BusinessLogic.computeActiveHouseMap(
            entries = lineEntries,
            preserveOrderBuildingIds = preserveIds,
            customHouseOrder = db.customHouseOrder
        )
        val orderedIds = BusinessLogic.orderedPlaceIdsForLine(db, lineEntries)
            .filter { bid -> activeAll.any { it.buildingId == bid } }

        if (orderedIds.isEmpty()) {
            return listOf(
                GeneratedLinePhoto(
                    id = lineName,
                    title = lineName,
                    bitmap = generateBitmap(context, db, lineName, null)
                )
            )
        }

        return orderedIds.map { bid ->
            val pl = db.buildings.firstOrNull { it.buildingId == bid }
            val nm = pl?.buildingName ?: activeAll.firstOrNull { it.buildingId == bid }?.buildingName.orEmpty()
            val prefix = when (pl?.type) {
                "society" -> "🏘️ "
                "shop" -> "🏪 "
                else -> "🏢 "
            }
            GeneratedLinePhoto(
                id = bid,
                title = "$prefix$nm",
                bitmap = generateBitmap(context, db, lineName, bid)
            )
        }
    }

    fun generateBitmap(
        context: Context,
        db: AppDatabase,
        lineName: String,
        targetBuildingId: String?
    ): Bitmap {
        val entries = db.paperEntries.filter {
            it.lineName == lineName && (targetBuildingId == null || it.buildingId == targetBuildingId)
        }
        val preserveIds = BusinessLogic.preserveOrderBuildingIds(db)
        val activeAll = BusinessLogic.computeActiveHouseMap(
            entries = entries,
            preserveOrderBuildingIds = preserveIds,
            customHouseOrder = db.customHouseOrder
        )

        val blocks = mutableListOf<PhotoBlock>()
        val bldgIds = BusinessLogic.orderedPlaceIdsForLine(db, entries)
            .filter { bid -> activeAll.any { it.buildingId == bid } }

        var globalWingIdx = 0

        for (bid in bldgIds) {
            val hs = activeAll.filter { it.buildingId == bid }
            val pl = db.buildings.firstOrNull { it.buildingId == bid }
            val nm = pl?.buildingName ?: hs.firstOrNull()?.buildingName.orEmpty()
            val prefix = when (pl?.type) {
                "society" -> "સોસાયટી: "
                "shop" -> "દુકાન: "
                else -> "બિલ્ડિંગ: "
            }
            blocks.add(PhotoBlock.BuildingBox("$prefix$nm"))

            val isSociety = pl?.type == "society"
            val isShop = pl?.type == "shop"
            val hasCustomOrder = !db.customHouseOrder[bid].isNullOrEmpty()
            val houseGroups = hs.map { BusinessLogic.wingOfHouse(it.houseNumber) }
            val contiguousByGroup = run {
                val seen = mutableSetOf<String>()
                var prev: String? = null
                var ok = true
                for (g in houseGroups) {
                    if (g != prev) {
                        if (g in seen) { ok = false; break }
                        seen.add(g)
                        prev = g
                    }
                }
                ok
            }

            if (isShop) {
                val bgCol = Color.parseColor("#ECFDF5")
                val zebraCol = Color.parseColor("#F0FDF4")
                blocks.add(PhotoBlock.HouseTableHeader("દુકાનનું નામ", bgColor = Color.parseColor("#A7F3D0")))
                hs.forEachIndexed { idx, h ->
                    val activePapers = h.papers.filter { it in AppConstants.PAPER_CATEGORIES }
                    if (activePapers.isNotEmpty()) {
                        blocks.add(PhotoBlock.HouseRow(h.houseNumber.ifBlank { nm }, activePapers, bgColor = if (idx % 2 == 1) zebraCol else bgCol, frameColor = Color.parseColor("#059669")))
                    }
                }
                blocks.add(PhotoBlock.Gap(10f))
            } else if ((isSociety || hasCustomOrder) && !contiguousByGroup) {
                // Interleaved gali / manually reordered entries: preserve exact saved order
                val bgCol = Color.parseColor("#FEF3C7")
                val zebraCol = Color.parseColor("#FFFBEB")
                blocks.add(PhotoBlock.HouseTableHeader(bgColor = Color.parseColor("#FDE68A")))
                hs.forEachIndexed { idx, h ->
                    val activePapers = h.papers.filter { it in AppConstants.PAPER_CATEGORIES }
                    if (activePapers.isNotEmpty()) {
                        val w = BusinessLogic.wingOfHouse(h.houseNumber)
                        val displayHouse = if (isSociety && w.isNotEmpty()) {
                            "${BusinessLogic.formatGroupLabel(w, true)} - ${BusinessLogic.stripGroupPrefix(h.houseNumber, w)}"
                        } else h.houseNumber
                        blocks.add(PhotoBlock.HouseRow(displayHouse, activePapers, bgColor = if (idx % 2 == 1) zebraCol else bgCol, frameColor = Color.parseColor("#D97706")))
                    }
                }
                blocks.add(PhotoBlock.Gap(10f))
            } else {
                val wings = houseGroups
                    .distinct()
                    .let { list -> if (isSociety || hasCustomOrder) list else list.sortedWith(BusinessLogic::compareGroupCodes) }
                val hasMultipleWings = wings.size > 1 || wings.firstOrNull()?.isNotEmpty() == true

                wings.forEach { w ->
                    val paletteIdx = globalWingIdx++ % wingPalette.size
                    val accentCol = wingPalette[paletteIdx]
                    val wingBg = wingBgPalette[paletteIdx]
                    val wingZebra = wingZebraPalette[paletteIdx]

                    val wh = hs.filter { BusinessLogic.wingOfHouse(it.houseNumber) == w }
                    if (hasMultipleWings) {
                        val bandText = when {
                            w.isEmpty() -> if (isSociety) "ગલી વગર" else "વિંગ વગર"
                            isSociety -> BusinessLogic.formatGroupLabel(w, true)
                            else -> "WING $w"
                        }
                        blocks.add(PhotoBlock.WingBand(text = bandText, color = accentCol, bgColor = wingBg))
                    }
                    blocks.add(PhotoBlock.HouseTableHeader(bgColor = wingBg))
                    wh.forEachIndexed { idx, h ->
                        val activePapers = h.papers.filter { it in AppConstants.PAPER_CATEGORIES }
                        if (activePapers.isNotEmpty()) {
                            val displayHouse = if (isSociety && w.isNotEmpty()) {
                                val numPart = BusinessLogic.stripGroupPrefix(h.houseNumber, w)
                                "${BusinessLogic.formatGroupLabel(w, true)} - $numPart"
                            } else {
                                h.houseNumber
                            }
                            blocks.add(
                                PhotoBlock.HouseRow(
                                    house = displayHouse,
                                    papers = activePapers,
                                    bgColor = if (idx % 2 == 1) wingZebra else wingBg,
                                    frameColor = accentCol
                                )
                            )
                        }
                    }
                    if (hasMultipleWings) {
                        val wingItems = activeCategoryCounts(wh)
                        if (wingItems.isNotEmpty()) {
                            val wLabel = when {
                                w.isEmpty() -> "કુલ"
                                isSociety -> "${BusinessLogic.formatGroupLabel(w, true)} કુલ"
                                else -> "WING $w કુલ"
                            }
                            blocks.add(PhotoBlock.Gap(8f, bgColor = wingBg))
                            blocks.add(PhotoBlock.TotalTable(wLabel, wingItems, grandStyle = false, sectionBgColor = wingBg))
                        }
                    }
                    blocks.add(PhotoBlock.Gap(14f))
                }
            }

            val bldgItems = activeCategoryCounts(hs)
            if (bldgItems.isNotEmpty()) {
                blocks.add(PhotoBlock.TotalTable("કુલ ($nm)", bldgItems, grandStyle = true))
                blocks.add(PhotoBlock.Gap(12f))
            }
        }

        val width = 1000
        val pad = 28f
        val innerW = width - pad * 2
        val headerBoxTop = 24f
        val headerBoxHeight = 106f
        val contentStartY = headerBoxTop + headerBoxHeight + 18f
        val contentHeight = if (blocks.isEmpty()) 90f else blocks.sumOf { it.height.toDouble() }.toFloat()
        val height = (contentStartY + contentHeight + 30f).toInt().coerceAtLeast(280)

        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        val gujFont = ResourcesCompat.getFont(context, R.font.noto_sans_gujarati) ?: Typeface.DEFAULT
        val boldFont = Typeface.create(gujFont, Typeface.BOLD)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE }

        // If a single building with a single wing is generated, tint the entire outer page gently to match that wing!
        val distinctWingBgs = blocks.filterIsInstance<PhotoBlock.WingBand>().map { it.bgColor }.distinct()
        val pageBg = if (distinctWingBgs.size == 1) distinctWingBgs.first() else Color.WHITE
        canvas.drawColor(pageBg)

        // 1. TOP BOX: PREET NEWS PAPER
        val headerRect = RectF(pad, headerBoxTop, width - pad, headerBoxTop + headerBoxHeight)
        paint.color = Color.parseColor("#0F4C81")
        canvas.drawRoundRect(headerRect, 14f, 14f, paint)
        strokePaint.color = Color.parseColor("#F59E0B")
        strokePaint.strokeWidth = 4f
        canvas.drawRoundRect(headerRect, 14f, 14f, strokePaint)

        paint.typeface = boldFont
        paint.textAlign = Paint.Align.CENTER
        paint.color = Color.WHITE
        paint.textSize = 42f
        canvas.drawText("PREET NEWS PAPER", width / 2f, headerBoxTop + 56f, paint)

        paint.textSize = 22f
        paint.color = Color.parseColor("#FCD34D")
        val subLine = "$lineName  ·  ${BusinessLogic.todayDisplay()}  ·  કુલ ઘર: ${activeAll.size}"
        canvas.drawText(subLine, width / 2f, headerBoxTop + 88f, paint)
        paint.textAlign = Paint.Align.LEFT

        var y = contentStartY
        if (blocks.isEmpty()) {
            paint.color = Color.parseColor("#64748B")
            paint.textSize = 28f
            paint.textAlign = Paint.Align.CENTER
            canvas.drawText("કોઈ ચાલુ પેપર નથી", width / 2f, y + 48f, paint)
            return bitmap
        }

        val houseColW = 264f
        val borderColor = Color.parseColor("#475569")

        for (b in blocks) {
            when (b) {
                is PhotoBlock.Gap -> {
                    b.bgColor?.let { bg ->
                        paint.color = bg
                        canvas.drawRect(0f, y, width.toFloat(), y + b.height, paint)
                    }
                }

                is PhotoBlock.BuildingBox -> {
                    val box = RectF(pad, y + 4f, width - pad, y + b.height - 6f)
                    paint.color = Color.parseColor("#EFF6FF")
                    canvas.drawRoundRect(box, 10f, 10f, paint)
                    strokePaint.color = Color.parseColor("#0F4C81")
                    strokePaint.strokeWidth = 3f
                    canvas.drawRoundRect(box, 10f, 10f, strokePaint)

                    paint.typeface = boldFont
                    paint.textAlign = Paint.Align.CENTER
                    paint.color = Color.parseColor("#0F4C81")
                    paint.textSize = 31f
                    canvas.drawText(b.name, width / 2f, centeredBaseline(y + 4f, b.height - 10f, paint), paint)
                    paint.textAlign = Paint.Align.LEFT
                }

                is PhotoBlock.WingBand -> {
                    // Full-width tinted background strip behind each wing band
                    paint.color = b.bgColor
                    canvas.drawRect(0f, y - 4f, width.toFloat(), y + b.height, paint)

                    paint.color = b.color
                    canvas.drawRect(pad, y, width - pad, y + b.height, paint)
                    strokePaint.color = b.color
                    strokePaint.strokeWidth = 2.5f
                    canvas.drawRect(pad, y, width - pad, y + b.height, strokePaint)

                    paint.color = Color.WHITE
                    paint.textSize = 25f
                    paint.typeface = boldFont
                    canvas.drawText(b.text, pad + 18f, centeredBaseline(y, b.height, paint), paint)
                }

                is PhotoBlock.HouseTableHeader -> {
                    paint.color = b.bgColor
                    canvas.drawRect(0f, y, width.toFloat(), y + b.height, paint)

                    val rect = RectF(pad, y, width - pad, y + b.height)
                    paint.color = b.bgColor
                    canvas.drawRect(rect, paint)
                    strokePaint.color = borderColor
                    strokePaint.strokeWidth = 2f
                    canvas.drawRect(rect, strokePaint)
                    canvas.drawLine(pad + houseColW, y, pad + houseColW, y + b.height, strokePaint)

                    paint.color = Color.parseColor("#0F172A")
                    paint.textSize = 22f
                    paint.typeface = boldFont
                    val headerBase = centeredBaseline(y, b.height, paint)
                    canvas.drawText(b.firstColLabel, pad + 18f, headerBase, paint)
                    canvas.drawText("પેપર કેટેગરી", pad + houseColW + 18f, headerBase, paint)
                }

                is PhotoBlock.HouseRow -> {
                    // Tint entire full-width strip behind the row to give each wing a complete distinct background!
                    paint.color = b.bgColor
                    canvas.drawRect(0f, y, width.toFloat(), y + b.height, paint)

                    val rect = RectF(pad, y, width - pad, y + b.height)
                    paint.color = b.bgColor
                    canvas.drawRect(rect, paint)
                    strokePaint.color = b.frameColor ?: Color.parseColor("#94A3B8")
                    strokePaint.strokeWidth = 1.5f
                    canvas.drawRect(rect, strokePaint)
                    canvas.drawLine(pad + houseColW, y, pad + houseColW, y + b.height, strokePaint)

                    val houseColor = catHexColors[b.papers.firstOrNull()] ?: Color.parseColor("#0F172A")
                    paint.color = houseColor
                    paint.textSize = 26f
                    paint.typeface = boldFont
                    canvas.drawText(b.house, pad + 18f, centeredBaseline(y, b.height, paint), paint)

                    var px = pad + houseColW + 16f
                    paint.textSize = 22f
                    for (cat in b.papers) {
                        val tw = paint.measureText(cat)
                        val chipRect = RectF(px, y + 8f, px + tw + 20f, y + b.height - 8f)
                        paint.color = catHexColors[cat] ?: Color.parseColor("#0F4C81")
                        canvas.drawRoundRect(chipRect, 6f, 6f, paint)
                        paint.color = Color.WHITE
                        canvas.drawText(cat, px + 10f, centeredBaseline(chipRect.top, chipRect.height(), paint), paint)
                        px += tw + 30f
                    }
                }

                is PhotoBlock.TotalTable -> {
                    b.sectionBgColor?.let { sbg ->
                        paint.color = sbg
                        canvas.drawRect(0f, y, width.toFloat(), y + b.height + 6f, paint)
                    }
                    val titleH = if (b.grandStyle) 38f else 34f
                    val headerH = if (b.grandStyle) 40f else 36f
                    val valueH = (b.height - titleH - headerH - 2f).coerceAtLeast(44f)
                    val colCount = b.items.size + 1
                    val colW = innerW / colCount.toFloat()

                    paint.color = if (b.grandStyle) Color.parseColor("#0A355C") else Color.parseColor("#334155")
                    canvas.drawRect(pad, y, width - pad, y + titleH, paint)
                    paint.color = if (b.grandStyle) Color.parseColor("#FCD34D") else Color.WHITE
                    paint.textSize = if (b.grandStyle) 22f else 21f
                    paint.typeface = boldFont
                    paint.textAlign = Paint.Align.CENTER
                    canvas.drawText(b.title, width / 2f, centeredBaseline(y, titleH, paint), paint)

                    val hy = y + titleH
                    val vy = hy + headerH
                    val sumAll = b.items.sumOf { it.second }

                    b.items.forEachIndexed { idx, (cat, count) ->
                        val cx = pad + idx * colW
                        val catCol = catHexColors[cat] ?: Color.parseColor("#0F4C81")
                        paint.color = catCol
                        canvas.drawRect(cx, hy, cx + colW, vy, paint)
                        paint.color = Color.WHITE
                        paint.textSize = 22f
                        canvas.drawText(cat, cx + colW / 2f, centeredBaseline(hy, headerH, paint), paint)

                        paint.color = Color.WHITE
                        canvas.drawRect(cx, vy, cx + colW, vy + valueH, paint)
                        paint.color = catCol
                        paint.textSize = if (b.grandStyle) 34f else 28f
                        canvas.drawText(count.toString(), cx + colW / 2f, centeredBaseline(vy, valueH, paint), paint)

                        strokePaint.color = borderColor
                        strokePaint.strokeWidth = 2f
                        canvas.drawRect(cx, hy, cx + colW, vy, strokePaint)
                        canvas.drawRect(cx, vy, cx + colW, vy + valueH, strokePaint)
                    }

                    val tx = pad + b.items.size * colW
                    paint.color = Color.parseColor("#0F172A")
                    canvas.drawRect(tx, hy, tx + colW, vy, paint)
                    paint.color = Color.WHITE
                    paint.textSize = 22f
                    canvas.drawText("TOTAL", tx + colW / 2f, centeredBaseline(hy, headerH, paint), paint)

                    paint.color = Color.parseColor("#FEF3C7")
                    canvas.drawRect(tx, vy, tx + colW, vy + valueH, paint)
                    paint.color = Color.parseColor("#0F172A")
                    paint.textSize = if (b.grandStyle) 36f else 30f
                    canvas.drawText(sumAll.toString(), tx + colW / 2f, centeredBaseline(vy, valueH, paint), paint)

                    strokePaint.color = borderColor
                    strokePaint.strokeWidth = 2.5f
                    canvas.drawRect(tx, hy, tx + colW, vy, strokePaint)
                    canvas.drawRect(tx, vy, tx + colW, vy + valueH, strokePaint)
                    canvas.drawRect(pad, y, width - pad, vy + valueH, strokePaint)

                    paint.textAlign = Paint.Align.LEFT
                }
            }
            y += b.height
        }

        return bitmap
    }

    fun shareBitmap(context: Context, bitmap: Bitmap, title: String = "લાઇન લિસ્ટ") {
        val dir = File(context.cacheDir, "shared_images").apply { mkdirs() }
        val safeName = title.replace(Regex("[^A-Za-z0-9_]"), "_").take(24).ifBlank { "list" }
        val file = File(dir, "preet_${safeName}_${System.currentTimeMillis() % 10000}.png")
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

    fun shareMultipleBitmaps(context: Context, photos: List<GeneratedLinePhoto>, title: String = "લાઇન લિસ્ટ ફોટા") {
        if (photos.isEmpty()) return
        if (photos.size == 1) {
            shareBitmap(context, photos.first().bitmap, photos.first().title)
            return
        }
        val dir = File(context.cacheDir, "shared_images").apply { mkdirs() }
        val uris = ArrayList<Uri>()
        photos.forEachIndexed { idx, p ->
            val file = File(dir, "preet_line_${idx + 1}_${System.currentTimeMillis() % 10000}.png")
            FileOutputStream(file).use { out ->
                p.bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
            }
            uris.add(FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file))
        }
        val shareIntent = Intent(Intent.ACTION_SEND_MULTIPLE).apply {
            type = "image/png"
            putParcelableArrayListExtra(Intent.EXTRA_STREAM, uris)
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
