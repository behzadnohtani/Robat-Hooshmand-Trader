package ir.demo.trader

import android.app.Activity
import android.os.Bundle
import android.graphics.Color
import android.view.Gravity
import android.widget.*

class MainActivity : Activity() {
    private var balance = 20.0
    private var pending: Signal? = null
    private lateinit var balanceView: TextView
    private lateinit var resultView: TextView
    private lateinit var historyView: TextView
    private val history = mutableListOf<String>()

    data class Signal(val symbol: String, val direction: String, val entry: Double,
                      val stop: Double, val target: Double, val timeframe: String)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = Color.rgb(16, 24, 39)
        window.navigationBarColor = Color.rgb(11, 18, 32)

        val page = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(24, 28, 24, 24)
            setBackgroundColor(Color.rgb(11, 18, 32))
            layoutDirection = LinearLayout.LAYOUT_DIRECTION_RTL
        }
        fun text(value: String, size: Float = 16f, color: Int = Color.WHITE): TextView =
            TextView(this).apply {
                text = value; textSize = size; setTextColor(color)
                setPadding(0, 10, 0, 10)
            }
        fun button(label: String, action: () -> Unit) = Button(this).apply {
            text = label; isAllCaps = false; setOnClickListener { action() }
        }

        page.addView(text("🤖 ربات هوشمند تریدر", 23f))
        page.addView(text("نسخه نمایشی • معاملات فیوچرز • بدون پول واقعی", 12f, Color.LTGRAY))
        balanceView = text("موجودی آزمایشی: $20.00", 20f, Color.rgb(32, 201, 151))
        page.addView(balanceView)

        val symbols = listOf("BTC/USDT", "ETH/USDT", "SOL/USDT", "BNB/USDT", "XRP/USDT")
        val symbolPicker = Spinner(this).apply {
            adapter = ArrayAdapter(this@MainActivity, android.R.layout.simple_spinner_dropdown_item, symbols)
        }
        val frames = listOf("انتخاب خودکار", "۱ دقیقه", "۵ دقیقه", "۱۵ دقیقه", "۳۰ دقیقه", "۱ ساعت", "۴ ساعت", "روزانه")
        val framePicker = Spinner(this).apply {
            adapter = ArrayAdapter(this@MainActivity, android.R.layout.simple_spinner_dropdown_item, frames)
        }
        page.addView(text("انتخاب نماد", 14f, Color.LTGRAY)); page.addView(symbolPicker)
        page.addView(text("تایم‌فریم", 14f, Color.LTGRAY)); page.addView(framePicker)

        resultView = text("هنوز سیگنالی ساخته نشده است.", 16f)
        page.addView(resultView)
        page.addView(button("ساخت سیگنال نمایشی") {
            val symbol = symbolPicker.selectedItem.toString()
            val side = if (System.currentTimeMillis() % 2L == 0L) "لانگ" else "شورت"
            val base = when (symbol) {
                "BTC/USDT" -> 90000.0
                "ETH/USDT" -> 3000.0
                "SOL/USDT" -> 140.0
                "BNB/USDT" -> 650.0
                else -> 2.0
            }
            val entry = base
            val stop = if (side == "لانگ") entry * 0.99 else entry * 1.01
            val target = if (side == "لانگ") entry * 1.02 else entry * 0.98
            pending = Signal(symbol, side, entry, stop, target, framePicker.selectedItem.toString())
            resultView.text = "سیگنال نمونه: $side\n${pending!!.symbol} • ${pending!!.timeframe}\nورود فرضی: ${"%.4f".format(entry)}\nحد ضرر: ${"%.4f".format(stop)}\nحد سود: ${"%.4f".format(target)}\n\nاین داده‌ها ساختگی‌اند؛ تحلیل بازار نیستند."
        })
        page.addView(button("تأیید و ثبت معامله آزمایشی") {
            val s = pending
            if (s == null) {
                Toast.makeText(this, "ابتدا یک سیگنال بسازید", Toast.LENGTH_SHORT).show()
            } else {
                history.add("${s.symbol} | ${s.direction} | ورود ${"%.4f".format(s.entry)} | در انتظار نتیجه")
                historyView.text = history.takeLast(10).joinToString("\n")
                Toast.makeText(this, "در نسخه نمایشی ثبت شد؛ سفارش واقعی ارسال نشد.", Toast.LENGTH_LONG).show()
                pending = null
            }
        })
        page.addView(text("تاریخچه معاملات آزمایشی", 17f))
        historyView = text("هنوز معامله‌ای ثبت نشده است.", 13f, Color.LTGRAY)
        page.addView(historyView)
        page.addView(text("توجه: این نسخه فقط پوسته اولیه است. داده زنده، اندیکاتورها، محاسبه سود/زیان و اتصال صرافی هنوز پیاده‌سازی نشده‌اند. هیچ سیگنال یا سفارش واقعی ارائه نمی‌کند.", 12f, Color.YELLOW))
        val scroll = ScrollView(this).apply { addView(page) }
        setContentView(scroll)
    }
}
