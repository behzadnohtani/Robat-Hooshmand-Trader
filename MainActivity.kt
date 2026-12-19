package ir.demo.trader

import android.app.Activity
import android.os.Bundle
import android.graphics.Color
import android.view.Gravity
import android.widget.*
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.util.Locale

class MainActivity : Activity() {

    private lateinit var priceView: TextView
    private lateinit var signalView: TextView
    private lateinit var statusView: TextView
    private lateinit var symbolPicker: Spinner

    private val pairs = mapOf(
        "BTC/USD" to "XBTUSD",
        "ETH/USD" to "ETHUSD",
        "SOL/USD" to "SOLUSD"
    )

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        window.statusBarColor = Color.rgb(16, 24, 39)

        val page = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(24, 30, 24, 30)
            setBackgroundColor(Color.rgb(11, 18, 32))
        }

        fun addText(value: String, size: Float): TextView {
            return TextView(this).apply {
                text = value
                textSize = size
                setTextColor(Color.WHITE)
                setPadding(0, 12, 0, 12)
                page.addView(this)
            }
        }

        addText("🤖 ربات هوشمند تریدر", 24f)
        addText("اتصال واقعی به صرافی Kraken", 15f)

        statusView = addText("وضعیت: آماده اتصال", 14f)

        symbolPicker = Spinner(this)

        symbolPicker.adapter = ArrayAdapter(
            this,
            android.R.layout.simple_spinner_dropdown_item,
            pairs.keys.toList()
        )

        page.addView(symbolPicker)

        priceView = addText("قیمت: در انتظار دریافت", 20f)

        signalView = addText(
            "هنوز تحلیلی انجام نشده است.",
            16f
        )

        val analyzeButton = Button(this).apply {
            text = "دریافت قیمت و تحلیل بازار"
            isAllCaps = false
        }

        page.addView(analyzeButton)

        analyzeButton.setOnClickListener {
            analyzeButton.isEnabled = false
            statusView.text = "در حال اتصال به Kraken..."

            Thread {
                try {
                    val symbol = symbolPicker.selectedItem.toString()
                    val pair = pairs[symbol]!!

                    val price = getPrice(pair)
                    val closes = getCandles(pair)

                    val ema20 = calculateEMA(closes, 20)
                    val ema50 = calculateEMA(closes, 50)
                    val rsi = calculateRSI(closes)

                    val signal = when {
                        ema20 > ema50 && rsi in 45.0..68.0 ->
                            "روند صعودی - بررسی فرصت خرید"

                        ema20 < ema50 ->
                            "روند نزولی - عدم ورود"

                        else ->
                            "بازار خنثی - انتظار"
                    }

                    runOnUiThread {
                        priceView.text = String.format(
                            Locale.US,
                            "قیمت %s: %.4f USD",
                            symbol,
                            price
                        )

                        signalView.text = String.format(
                            Locale.US,
                            """
                            تحلیل بازار:

                            EMA20: %.4f
                            EMA50: %.4f
                            RSI: %.2f

                            نتیجه:
                            %s

                            حالت: معاملات آزمایشی
                            سفارش واقعی: غیرفعال
                            """.trimIndent(),
                            ema20,
                            ema50,
                            rsi,
                            signal
                        )

                        statusView.text = "اتصال موفق به Kraken"
                        analyzeButton.isEnabled = true
                    }

                } catch (e: Exception) {

                    runOnUiThread {
                        statusView.text =
                            "خطا: ${e.message}"

                        analyzeButton.isEnabled = true
                    }
                }
            }.start()
        }

        page.addView(
            TextView(this).apply {
                text = "⚠️ این نسخه فقط تحلیل و سیگنال آزمایشی دارد."
                textSize = 13f
                setTextColor(Color.YELLOW)
                setPadding(0, 25, 0, 10)
            }
        )

        val scroll = ScrollView(this)
        scroll.addView(page)
        setContentView(scroll)
    }

    private fun apiRequest(endpoint: String, pair: String): JSONObject {

        val url = URL(
            "https://api.kraken.com/0/public/$endpoint?pair=$pair"
        )

        val connection =
            url.openConnection() as HttpURLConnection

        connection.connectTimeout = 15000
        connection.readTimeout = 15000
        connection.requestMethod = "GET"

        try {
            val response = connection.inputStream
                .bufferedReader()
                .use { it.readText() }

            val json = JSONObject(response)

            val errors = json.getJSONArray("error")

            if (errors.length() > 0) {
                throw Exception(errors.toString())
            }

            return json.getJSONObject("result")

        } finally {
            connection.disconnect()
        }
    }

    private fun getPrice(pair: String): Double {

        val result = apiRequest("Ticker", pair)

        val key = result.keys().asSequence().first()

        return result.getJSONObject(key)
            .getJSONArray("c")
            .getString(0)
            .toDouble()
    }

    private fun getCandles(pair: String): List<Double> {

        val result = apiRequest("OHLC", "$pair&interval=60")

        val key = result.keys()
            .asSequence()
            .first { it != "last" }

        val candles = result.getJSONArray(key)

        val closes = mutableListOf<Double>()

        for (i in 0 until candles.length() - 1) {
            val candle = candles.getJSONArray(i)
            closes.add(candle.getString(4).toDouble())
        }

        if (closes.size < 50) {
            throw Exception("داده کافی برای تحلیل وجود ندارد")
        }

        return closes
    }

    private fun calculateEMA(
        prices: List<Double>,
        period: Int
    ): Double {

        val alpha = 2.0 / (period + 1)

        var ema = prices.first()

        for (price in prices.drop(1)) {
            ema = alpha * price + (1 - alpha) * ema
        }

        return ema
    }

    private fun calculateRSI(
        prices: List<Double>
    ): Double {

        var gains = 0.0
        var losses = 0.0

        for (i in prices.size - 14 until prices.size) {

            val change = prices[i] - prices[i - 1]

            if (change > 0) {
                gains += change
            } else {
                losses -= change
            }
        }

        val averageGain = gains / 14
        val averageLoss = losses / 14

        if (averageLoss == 0.0) {
            return if (averageGain == 0.0) 50.0 else 100.0
        }

        val rs = averageGain / averageLoss

        return 100.0 - (100.0 / (1.0 + rs))
    }
}
