package com.infinix.camhelper

import android.Manifest
import android.content.ActivityNotFoundException
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.MediaStore
import android.provider.Settings
import android.view.Gravity
import android.view.View
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat

class MainActivity : AppCompatActivity() {

    private lateinit var overlayStatusTv: TextView
    private lateinit var notifStatusTv: TextView
    private lateinit var serviceBtn: Button

    private val notifPermissionLauncher =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) {
            refreshStatus()
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val rootScroll = ScrollView(this).apply {
            setBackgroundColor(Color.parseColor("#0D1117"))
            layoutDirection = View.LAYOUT_DIRECTION_RTL
        }

        val col = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(28), dp(20), dp(28))
        }
        rootScroll.addView(col)

        val badgeTv = TextView(this).apply {
            text = "مخصص لجهاز Infinix Note 30 VIP"
            setTextColor(Color.parseColor("#10B981"))
            textSize = 12f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            setPadding(dp(12), dp(5), dp(12), dp(5))
            background = cardBg("#064E3B", "#10B981", dp(1), 20)
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            )
        }
        col.addView(badgeTv)

        col.addView(TextView(this).apply {
            text = "مساعد كاميرا انفنكس العائم"
            setTextColor(Color.WHITE)
            textSize = 24f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            setPadding(0, dp(12), 0, dp(6))
        })

        col.addView(TextView(this).apply {
            text = "يظهر فوق كاميرا الجهاز الأصلية بفقاعة عائمة فيها أوضاع التصوير (نهار، ليل، بورتريه، فيديو، منتجات، Pro) + قائمة الـ 22 خطوة التفاعلية + شبكات تأطير يمرّ من خلالها اللمس + ميزان أفق مباشر + مؤقت 3/5/7 ثواني."
            setTextColor(Color.parseColor("#9CA3AF"))
            textSize = 13.5f
            setLineSpacing(0f, 1.35f)
            setPadding(0, 0, 0, dp(18))
        })

        val permCard = makeCard().apply {
            addView(sectionHeading("1) صلاحية الظهور فوق الكاميرا"))
            overlayStatusTv = TextView(this@MainActivity).apply {
                textSize = 13f
                setPadding(0, dp(4), 0, dp(10))
            }
            addView(overlayStatusTv)

            addView(makeActionButton("تفعيل الظهور فوق التطبيقات الأخرى", "#1F2937", "#F0F6FC") {
                val intent = Intent(
                    Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                    Uri.parse("package:$packageName")
                )
                startActivity(intent)
            })
        }
        col.addView(permCard)

        val notifCard = makeCard().apply {
            addView(sectionHeading("2) صلاحية الإشعار (لإبقاء الخدمة شغالة)"))
            notifStatusTv = TextView(this@MainActivity).apply {
                textSize = 13f
                setPadding(0, dp(4), 0, dp(10))
            }
            addView(notifStatusTv)

            addView(makeActionButton("منح صلاحية الإشعارات", "#1F2937", "#F0F6FC") {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                } else {
                    Toast.makeText(this@MainActivity, "مفعلة تلقائياً على هذا الإصدار", Toast.LENGTH_SHORT).show()
                }
            })
        }
        col.addView(notifCard)

        val launchCard = makeCard().apply {
            addView(sectionHeading("3) التشغيل فوق كاميرا الجهاز الأصلية"))

            serviceBtn = makeActionButton("تشغيل المساعد العائم", "#F59E0B", "#0D1117") {
                if (!Settings.canDrawOverlays(this@MainActivity)) {
                    Toast.makeText(this@MainActivity, "فعّل صلاحية الظهور فوق التطبيقات أولاً", Toast.LENGTH_LONG).show()
                    return@makeActionButton
                }
                if (OverlayService.isRunning) {
                    stopService(Intent(this@MainActivity, OverlayService::class.java))
                    serviceBtn.postDelayed({ refreshStatus() }, 250)
                } else {
                    val intent = Intent(this@MainActivity, OverlayService::class.java).apply {
                        action = OverlayService.ACTION_START
                    }
                    ContextCompat.startForegroundService(this@MainActivity, intent)
                    serviceBtn.postDelayed({ refreshStatus() }, 300)
                }
            }
            addView(serviceBtn)

            val openCamBtn = makeActionButton("تشغيل المساعد + فتح كاميرا الجهاز", "#10B981", "#0D1117") {
                if (!Settings.canDrawOverlays(this@MainActivity)) {
                    Toast.makeText(this@MainActivity, "فعّل صلاحية الظهور فوق التطبيقات أولاً", Toast.LENGTH_LONG).show()
                    return@makeActionButton
                }
                if (!OverlayService.isRunning) {
                    val svc = Intent(this@MainActivity, OverlayService::class.java).apply {
                        action = OverlayService.ACTION_START
                    }
                    ContextCompat.startForegroundService(this@MainActivity, svc)
                }
                openNativeCamera()
            }
            (openCamBtn.layoutParams as LinearLayout.LayoutParams).topMargin = dp(8)
            addView(openCamBtn)
        }
        col.addView(launchCard)

        val xosCard = makeCard().apply {
            addView(sectionHeading("نصيحة سريعة لنظام Infinix XOS"))
            addView(TextView(this@MainActivity).apply {
                text = "إذا لاحظت إن النظام يغلق الفقاعة العائمة وأنت تصوّر، ادخل على معلومات التطبيق ← البطارية ← اختر (غير مقيّد / Unrestricted)."
                setTextColor(Color.parseColor("#D1D5DB"))
                textSize = 12.5f
                setLineSpacing(0f, 1.3f)
                setPadding(0, dp(4), 0, dp(10))
            })
            addView(makeActionButton("فتح إعدادات البطارية للتطبيق", "#1F2937", "#E5E7EB") {
                val i = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                    data = Uri.parse("package:$packageName")
                }
                startActivity(i)
            })
        }
        col.addView(xosCard)

        col.addView(TextView(this).apply {
            text = "ملاحظة: التطبيق يعمل كطبقة مساعدة بصرية شفافة فوق كاميرا الجهاز الأصلية، ولا يتحكم آلياً بأزرار الكاميرا (كل اللمسات تمر مباشرة للكاميرا)."
            setTextColor(Color.parseColor("#6B7280"))
            textSize = 11.5f
            gravity = Gravity.CENTER
            setPadding(dp(8), dp(8), dp(8), 0)
        })

        setContentView(rootScroll)
        refreshStatus()
    }

    override fun onResume() {
        super.onResume()
        refreshStatus()
    }

    private fun refreshStatus() {
        val overlayOk = Settings.canDrawOverlays(this)
        overlayStatusTv.text = if (overlayOk) "الحالة: مفعّلة وجاهزة ✓" else "الحالة: غير مفعّلة (مطلوبة)"
        overlayStatusTv.setTextColor(Color.parseColor(if (overlayOk) "#10B981" else "#F59E0B"))

        val notifOk = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) ==
                PackageManager.PERMISSION_GRANTED
        } else true
        notifStatusTv.text = if (notifOk) "الحالة: مفعّلة ✓" else "الحالة: غير مفعّلة (ينصح بتفعيلها)"
        notifStatusTv.setTextColor(Color.parseColor(if (notifOk) "#10B981" else "#F59E0B"))

        if (OverlayService.isRunning) {
            serviceBtn.text = "إيقاف المساعد العائم"
            serviceBtn.background = cardBg("#7F1D1D", "#EF4444", dp(1), 12)
            serviceBtn.setTextColor(Color.parseColor("#FECACA"))
        } else {
            serviceBtn.text = "تشغيل المساعد العائم"
            serviceBtn.background = cardBg("#F59E0B", "#F59E0B", 0, 12)
            serviceBtn.setTextColor(Color.parseColor("#0D1117"))
        }
    }

    private fun openNativeCamera() {
        try {
            val intent = Intent(MediaStore.INTENT_ACTION_STILL_IMAGE_CAMERA)
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            startActivity(intent)
        } catch (_: ActivityNotFoundException) {
            Toast.makeText(this, "تم تشغيل الفقاعة العائمة — افتح تطبيق الكاميرا يدوياً", Toast.LENGTH_LONG).show()
        }
    }

    private fun makeCard(): LinearLayout {
        return LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(16), dp(14), dp(16), dp(14))
            background = cardBg("#161B22", "#30363D", dp(1), 16)
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { bottomMargin = dp(12) }
        }
    }

    private fun sectionHeading(text: String): TextView {
        return TextView(this).apply {
            this.text = text
            setTextColor(Color.WHITE)
            textSize = 15f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            setPadding(0, 0, 0, dp(6))
        }
    }

    private fun makeActionButton(label: String, bgHex: String, fgHex: String, onClick: () -> Unit): Button {
        return Button(this).apply {
            text = label
            isAllCaps = false
            textSize = 13.5f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            setTextColor(Color.parseColor(fgHex))
            background = cardBg(bgHex, bgHex, 0, 12)
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                dp(46)
            )
            setOnClickListener { onClick() }
        }
    }

    private fun cardBg(fillHex: String, strokeHex: String, strokePx: Int, radiusDp: Int): GradientDrawable {
        return GradientDrawable().apply {
            shape = GradientDrawable.RECTANGLE
            cornerRadius = dp(radiusDp).toFloat()
            setColor(Color.parseColor(fillHex))
            if (strokePx > 0) setStroke(strokePx, Color.parseColor(strokeHex))
        }
    }

    private fun dp(value: Int): Int = (value * resources.displayMetrics.density).toInt()
}
