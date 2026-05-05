package org.example

import com.lowagie.text.Document
import com.lowagie.text.Font
import com.lowagie.text.Image
import com.lowagie.text.Paragraph
import com.lowagie.text.Phrase
import com.lowagie.text.pdf.PdfPTable
import com.lowagie.text.pdf.PdfWriter
import database.ProductSalesData
import org.knowm.xchart.BitmapEncoder
import org.knowm.xchart.BitmapEncoder.BitmapFormat
import org.knowm.xchart.CategoryChartBuilder
import java.awt.Color

/**
 * Funtions that provide analysis, visualisation and exportation of product sales data.
 *
 * Based on data of products insterted into the OrderProducts table
 *
 * This includes:
 * - Sorting and filtering sales data
 * - Aggregating category-level statistics
 * - Identifying trending products
 * - Generating bar charts for marketing dashboards
 * - Producing PDF marketing reports
 *
 * These functions are used in the Marketing dashboard
 */
object SalesFunctions {
    /**
     * Gets products sales data and sorts it
     *
     * Sorted descending by either units sold or revenue per product
     *
     * @param sort The sorting mode. sales, revenue, or any other value for no sorting.
     * @return A list of ProductSalesData sorted according to the chosen metric.
     */
    fun getFilterSalesData(sort: String): List<ProductSalesData> {
        val products = OrderQueries.getSalesData().let {
            when (sort) {
                "sales" -> it.sortedByDescending { it.total_sold }
                "revenue" -> it.sortedByDescending { it.total_revenue }
                else -> it
            }
        }
        return products
    }

    /**
     * Filters products sales data into categories and sorts again to make sure descending
     *
     * Sorted descending by either units sold or revenue per category
     *
     * @param sort The sorting mode. sales, revenue, or any other value for no sorting.
     * @return A map which stores category alongside metric type(sort) and the calculated result
     */
    fun getCategorySales(products: List<ProductSalesData>, sort: String): Map<String, Map<String, Double>> {
        val unsorted_category_totals = products
            .groupBy { it.category }
            .mapValues { (_, list) ->
                mapOf(
                    "sales" to list.sumOf { it.total_sold }.toDouble(),
                    "revenue" to list.sumOf { it.total_revenue }.toDouble(),
                )
            }
        val category_totals = unsorted_category_totals.let {
            when (sort) {
                "sales" ->
                    unsorted_category_totals
                        .toList()
                        .sortedByDescending { it.second["sales"] }
                        .toMap()
                "revenue" ->
                    unsorted_category_totals
                        .toList()
                        .sortedByDescending { it.second["revenue"] }
                        .toMap()
                else -> it
            }
        }
        return category_totals
    }

    /**
     * Calculates a measure of trending products from the products in product sales data
     * Sorted descending by the calculated score
     *
     * The score compares the percentage of total sales a product had in the last N sales
     * Against the percentage of sales all time.
     * Products that have sold more than usual will get a higher ratio and therefore be identified
     *
     * @param products The products sales data currently being analysed in the marketing page
     * @return A pair that links productSalesData for a product, and the trending calculated ratio
     */
    fun getTrendingSales(products: List<ProductSalesData>): List<Pair<ProductSalesData, Double>> {
        val N = 30
        val last_N_sales = OrderQueries.getSalesData(N)

        val scored_products = mutableListOf<Pair<database.ProductSalesData, Double>>()
        for (recent in last_N_sales) {
            for (product in products) {
                if (recent.product_id == product.product_id) {
                    val score = recent.percentage_sales / product.percentage_sales
                    scored_products.add(recent to score)
                }
            }
        }

        val ranked_products = scored_products
            .filter { it.second > 1.0 }
            .sortedByDescending { it.second }

        return ranked_products
    }

    /**
     * Builds a full marketing report PDF containing:
     * - Total sales and revenue
     * - Category-level statistics
     * - A bar chart image
     * - Top-selling products
     * - Trending products
     *
     * All parameters are calcualted using above functions in the marketing routes and then passed in
     *
     * The PDF is returned as a byte array
     *
     * @param total_sales Total units sold across all products.
     * @param total_revenue Total revenue across all products.
     * @param category_totals Aggregated category-level sales and revenue.
     * @param products Full list of products sorted by the chosen metric.
     * @param ranked_products Trending products with trend scores.
     * @param categoryBarBytes bytes for the image of the category bar chart.
     * @param sort The metric used for sorting (sales or revenue). Changes pdf title to relevant metric
     * @return A PDF document encoded as a byte array.
     */
    fun generatePDF(total_sales: Int, total_revenue: Double, category_totals: Map<String, Map<String, Double>>, products: List<ProductSalesData>, ranked_products: List<Pair<ProductSalesData, Double>>, categoryBarBytes: ByteArray, sort: String): ByteArray {
        val titleFont = Font(Font.HELVETICA, 20f, Font.BOLD)
        val subtitleFont = Font(Font.HELVETICA, 14f, Font.BOLD)
        val headerFont = Font(Font.HELVETICA, 12f, Font.BOLD)

        val output = java.io.ByteArrayOutputStream()
        val document = com.lowagie.text.Document()
        com.lowagie.text.pdf.PdfWriter.getInstance(document, output)

        document.open()

        document.add(com.lowagie.text.Paragraph("Marketing Report", titleFont))
        document.add(com.lowagie.text.Paragraph("Filtered by total $sort", subtitleFont))
        document.add(com.lowagie.text.Paragraph(" "))

        document.add(com.lowagie.text.Paragraph("Total units sold: $total_sales"))
        document.add(com.lowagie.text.Paragraph("Total revenue: £${String.format("%.2f", total_revenue)}"))
        document.add(com.lowagie.text.Paragraph(" "))

        document.add(com.lowagie.text.Paragraph("Sales by category", subtitleFont))
        document.add(com.lowagie.text.Paragraph(" "))

        val barChartImage = com.lowagie.text.Image.getInstance(categoryBarBytes)
        barChartImage.scaleToFit(500f, 300f)
        document.add(barChartImage)
        document.add(com.lowagie.text.Paragraph(" "))

        val categoriesTable = PdfPTable(3)
        categoriesTable.widthPercentage = 100f

        categoriesTable.addCell(Phrase("Category", headerFont))
        categoriesTable.addCell(Phrase("Sales", headerFont))
        categoriesTable.addCell(Phrase("Revenue", headerFont))

        for ((category, totals) in category_totals) {
            categoriesTable.addCell(category)
            categoriesTable.addCell(totals["sales"].toString())
            categoriesTable.addCell("£${String.format("%.2f", totals["revenue"])}")
        }

        document.add(categoriesTable)

        document.add(com.lowagie.text.Paragraph(" "))
        document.add(com.lowagie.text.Paragraph("Products with all time top sales:", subtitleFont))
        document.add(com.lowagie.text.Paragraph(" "))

        val topTable = PdfPTable(4)
        topTable.widthPercentage = 100f

        topTable.addCell(Phrase("product ID", headerFont))
        topTable.addCell(Phrase("product name", headerFont))
        topTable.addCell(Phrase("Sales", headerFont))
        topTable.addCell(Phrase("Revenue(£)", headerFont))

        for (product in products) {
            topTable.addCell("${product.product_id}")
            topTable.addCell("${product.product_name}")
            topTable.addCell("${product.total_sold}")
            topTable.addCell(String.format("%.2f", product.total_revenue))
        }

        document.add(topTable)

        document.add(com.lowagie.text.Paragraph(" "))
        document.add(com.lowagie.text.Paragraph("Currently trending products", subtitleFont))
        document.add(com.lowagie.text.Paragraph(" "))

        val trendingTable = PdfPTable(3)
        trendingTable.widthPercentage = 100f

        trendingTable.addCell(Phrase("product ID", headerFont))
        trendingTable.addCell(Phrase("product name", headerFont))
        trendingTable.addCell(Phrase("Sales ratio", headerFont))

        for (product in ranked_products) {
            trendingTable.addCell("${product.first.product_id}")
            trendingTable.addCell("${product.first.product_name}")
            trendingTable.addCell(String.format("%.2f", product.second))
        }

        document.add(trendingTable)

        document.close()
        return output.toByteArray()
    }

    /**
     * Generates a bar chart as an image showing either sales or revenue per category.
     *
     * The chart is inserted into both the marketing dashboard and the pdf download
     *
     * @param category_totals mapping category to sales and revenue.
     * @param sort The metric to plot ("sales" or "revenue").
     * @param bgColor The colour for the background so it can be edited to match the page (default white).
     * @return PNG image bytes of the generated chart.
     */
    fun generateCategoryBarChart(category_totals: Map<String, Map<String, Double>>, sort: String, bgColor: Color = Color(0xFFFFFF)): ByteArray {
        val labels = category_totals.keys.toList()
        val values = category_totals.values.map { category ->
            category[sort]
        }

        val chart = CategoryChartBuilder()
            .width(700)
            .height(450)
            .title("$sort per category")
            .xAxisTitle("Category")
            .yAxisTitle(sort)
            .build()

        val textColor = Color(0x4E635E) // Dark blue
        val barColor = Color(0x828C79) // Light blue

        chart.styler.axisTickLabelsColor = textColor
        chart.styler.chartFontColor = textColor
        chart.styler.axisTickMarksColor = textColor

        val font = java.awt.Font("SansSerif", java.awt.Font.PLAIN, 18)

        chart.styler.axisTickLabelsFont = font
        chart.styler.axisTitleFont = font
        chart.styler.chartTitleFont = font

        chart.styler.seriesColors = arrayOf(barColor)
        chart.styler.isLegendVisible = false
        chart.styler.chartBackgroundColor = bgColor
        chart.styler.plotBackgroundColor = bgColor
        chart.styler.isPlotBorderVisible = false
        chart.styler.isChartTitleBoxVisible = false

        chart.styler.axisTitlePadding = 25

        chart.addSeries(sort, labels, values)

        return BitmapEncoder.getBitmapBytes(chart, BitmapEncoder.BitmapFormat.PNG)
    }
}
