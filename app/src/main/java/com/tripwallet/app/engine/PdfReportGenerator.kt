package com.tripwallet.app.engine

import android.content.Context
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import com.tripwallet.app.data.CategoryEntity
import com.tripwallet.app.data.ExpenseEntity
import com.tripwallet.app.data.MemberEntity
import com.tripwallet.app.data.TripEntity
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object PdfReportGenerator {

    fun generateTripPdf(
        context: Context,
        trip: TripEntity,
        state: TripState,
        members: List<MemberEntity>,
        expenses: List<ExpenseEntity>,
        categories: List<CategoryEntity>
    ): File {
        val pdfDocument = PdfDocument()
        val pageInfo = PdfDocument.PageInfo.Builder(595, 842, 1).create() // Standard A4 (points)
        val page = pdfDocument.startPage(pageInfo)
        val canvas = page.canvas

        val titlePaint = Paint().apply {
            color = Color.rgb(16, 185, 129) // EmeraldPrimary
            textSize = 22f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            isAntiAlias = true
        }

        val subtitlePaint = Paint().apply {
            color = Color.rgb(100, 116, 139) // Slate muted
            textSize = 11f
            typeface = Typeface.DEFAULT
            isAntiAlias = true
        }

        val sectionPaint = Paint().apply {
            color = Color.rgb(30, 41, 59) // Deep slate
            textSize = 14f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            isAntiAlias = true
        }

        val headerPaint = Paint().apply {
            color = Color.rgb(71, 85, 105)
            textSize = 10f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            isAntiAlias = true
        }

        val bodyPaint = Paint().apply {
            color = Color.rgb(15, 23, 42)
            textSize = 10f
            typeface = Typeface.DEFAULT
            isAntiAlias = true
        }

        val linePaint = Paint().apply {
            color = Color.rgb(226, 232, 240)
            strokeWidth = 1f
        }

        val greenTextPaint = Paint().apply {
            color = Color.rgb(5, 150, 105)
            textSize = 10f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            isAntiAlias = true
        }

        val redTextPaint = Paint().apply {
            color = Color.rgb(220, 38, 38)
            textSize = 10f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            isAntiAlias = true
        }

        val memberMap = members.associateBy { it.id }
        val categoryMap = categories.associateBy { it.id }
        val dateFormat = SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.getDefault())

        var y = 40f

        // Document Title
        canvas.drawText("TripJar Expense Report", 40f, y, titlePaint)
        y += 18f
        canvas.drawText("Trip: ${trip.name}  •  Exported on ${dateFormat.format(Date())}", 40f, y, subtitlePaint)
        y += 15f
        canvas.drawLine(40f, y, 555f, y, linePaint)
        y += 24f

        // Financial Overview
        canvas.drawText("Financial Overview", 40f, y, sectionPaint)
        y += 16f

        val totalExpensesPaise = state.totalSpent
        val poolBalancePaise = state.poolCash
        canvas.drawText("Total Trip Spend: ${IndianCurrencyFormatter.format(totalExpensesPaise)}", 40f, y, bodyPaint)
        canvas.drawText("Pool Balance: ${IndianCurrencyFormatter.format(poolBalancePaise)}", 220f, y, bodyPaint)
        canvas.drawText("Total Expenses: ${expenses.size}", 400f, y, bodyPaint)
        y += 22f

        canvas.drawLine(40f, y, 555f, y, linePaint)
        y += 24f

        // Member Balances Table
        canvas.drawText("Member Balances & Settlements", 40f, y, sectionPaint)
        y += 18f

        canvas.drawText("MEMBER", 40f, y, headerPaint)
        canvas.drawText("PAID", 180f, y, headerPaint)
        canvas.drawText("SHARE", 300f, y, headerPaint)
        canvas.drawText("NET STANDING", 420f, y, headerPaint)
        y += 8f
        canvas.drawLine(40f, y, 555f, y, linePaint)
        y += 16f

        for (member in members) {
            val paid = state.memberPutIn[member.id] ?: 0L
            val share = state.memberNetShare[member.id] ?: 0L
            val net = state.memberBalances[member.id] ?: 0L

            canvas.drawText(member.name + if (member.isManager) " (Manager)" else "", 40f, y, bodyPaint)
            canvas.drawText(IndianCurrencyFormatter.format(paid), 180f, y, bodyPaint)
            canvas.drawText(IndianCurrencyFormatter.format(share), 300f, y, bodyPaint)

            val standingText = if (net > 0) "+${IndianCurrencyFormatter.format(net)} (Receives)"
            else if (net < 0) "-${IndianCurrencyFormatter.format(-net)} (Owes)"
            else "Settled (₹0)"
            val paint = if (net > 0) greenTextPaint else if (net < 0) redTextPaint else bodyPaint
            canvas.drawText(standingText, 420f, y, paint)

            y += 18f
            if (y > 800f) break
        }

        y += 10f
        canvas.drawLine(40f, y, 555f, y, linePaint)
        y += 24f

        // Recent Expenses Table
        canvas.drawText("Expenses Breakdown (Top 20)", 40f, y, sectionPaint)
        y += 18f

        canvas.drawText("DATE", 40f, y, headerPaint)
        canvas.drawText("TITLE & CATEGORY", 130f, y, headerPaint)
        canvas.drawText("PAID BY", 330f, y, headerPaint)
        canvas.drawText("AMOUNT", 460f, y, headerPaint)
        y += 8f
        canvas.drawLine(40f, y, 555f, y, linePaint)
        y += 16f

        val expDateFmt = SimpleDateFormat("dd MMM, hh:mm a", Locale.getDefault())
        val expensesToShow = expenses.take(20)
        for (exp in expensesToShow) {
            val cat = categoryMap[exp.categoryId]
            val payerName = if (exp.payerMemberId == null) "Trip Pool"
            else memberMap[exp.payerMemberId]?.name ?: "Member"

            canvas.drawText(expDateFmt.format(Date(exp.at)), 40f, y, bodyPaint)
            val titleWithCat = "${exp.title} (${cat?.name ?: "General"})"
            val truncatedTitle = if (titleWithCat.length > 32) titleWithCat.take(30) + "…" else titleWithCat
            canvas.drawText(truncatedTitle, 130f, y, bodyPaint)
            canvas.drawText(payerName, 330f, y, bodyPaint)
            canvas.drawText(IndianCurrencyFormatter.format(exp.amountPaise), 460f, y, bodyPaint)

            y += 18f
            if (y > 790f) break
        }

        // Footer
        val footerPaint = Paint().apply {
            color = Color.rgb(148, 163, 184)
            textSize = 9f
            isAntiAlias = true
        }
        canvas.drawText("Generated offline with TripJar 🤍 • Private & Encrypted on device", 40f, 820f, footerPaint)

        pdfDocument.finishPage(page)

        // Save PDF to cache directory
        val cleanTripName = trip.name.replace(Regex("[^a-zA-Z0-9_]"), "_")
        val outputFile = File(context.cacheDir, "TripJar_${cleanTripName}_Report.pdf")
        FileOutputStream(outputFile).use { out ->
            pdfDocument.writeTo(out)
        }
        pdfDocument.close()

        return outputFile
    }
}
