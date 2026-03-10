 package com.example.charity

 
import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import io.flutter.embedding.android.FlutterActivity
import io.flutter.embedding.engine.FlutterEngine
import io.flutter.plugin.common.MethodCall
import io.flutter.plugin.common.MethodChannel

class MainActivity : FlutterActivity() {

    private val CHANNEL = "wizzit_indent"

    private var pendingResult: MethodChannel.Result? = null
    private var pendingCall: String? = null

    private val ACTION_EMVCONFIG = "com.wizzitdigital.emv.sdk.oab.EMVCONFIG"
    private val ACTION_EMVTX     = "com.wizzitdigital.emv.sdk.oab.EMVTX"

    private val REQUEST_CODE_CONFIG = 1001
    private val REQUEST_CODE_PAY    = 1002

    override fun configureFlutterEngine(flutterEngine: FlutterEngine) {
        super.configureFlutterEngine(flutterEngine)

        MethodChannel(flutterEngine.dartExecutor.binaryMessenger, CHANNEL)
            .setMethodCallHandler { call: MethodCall, result: MethodChannel.Result ->
                when (call.method) {
                    "CONFIGURE" -> {
                        val config = hashMapOf<String, Any>(
                            "countryCode" to "0710",   
                            "currencyCode" to "0710",
                            "currencyExponent" to 2,
                            "readerLimit" to 100.00,
                            "enforcePINCVM" to false,
                            "mockStatusCode" to "00"
                        )
                        launchIntent(
                            action = ACTION_EMVCONFIG,
                            extras = config,
                            which = "CONFIGURE",
                            result = result,
                            requestCode = REQUEST_CODE_CONFIG
                        )
                    }
                    "PAYMENT" -> {
                        val amount = (call.argument<Int>("amount") ?: -1)
                        val tips = (call.argument<Int>("tips") ?: 0)
                        if (amount < 0) {
                            result.error("ARG_ERROR", "Missing Payment Data: amount must be Int (minor units).", null)
                            return@setMethodCallHandler
                        }
                        val data = hashMapOf<String, Any>(
                            "amount" to amount,
                            "transactionType" to "00" // purchase
                        )
                        launchIntent(
                            action = ACTION_EMVTX,
                            extras = data,
                            which = "PAYMENT",
                            result = result,
                            requestCode = REQUEST_CODE_PAY
                        )
                    }
                    
                    else -> result.notImplemented()
                }
            }
    }

    private fun launchIntent(
        action: String,
        extras: Map<String, Any>,
        which: String,
        result: MethodChannel.Result,
        requestCode: Int
    ) {
        try {
            val intent = Intent(action).apply {
                addCategory(Intent.CATEGORY_DEFAULT)
                for ((k, v) in extras) {
                    when (v) {
                        is String -> putExtra(k, v)
                        is Int -> putExtra(k, v)
                        is Double -> putExtra(k, v)
                        is Float -> putExtra(k, v)
                        is Boolean -> putExtra(k, v)
                        is Long -> putExtra(k, v)
                        else -> putExtra(k, v.toString())
                    }
                }
            }

            val pm: PackageManager = packageManager
            val resolveList = pm.queryIntentActivities(intent, PackageManager.MATCH_DEFAULT_ONLY)
            if (resolveList.isNullOrEmpty()) {
                result.error(
                    "NO_TARGET",
                    "Payment App Not Installed or Intent not resolvable ($which). Action=$action",
                    null
                )
                return
            }

            if (pendingResult != null) {
                result.error("ALREADY_RUNNING", "Another $which flow is in progress.", null)
                return
            }

            pendingResult = result
            pendingCall = which

            // Use classic startActivityForResult
            startActivityForResult(intent, requestCode)

        } catch (anf: ActivityNotFoundException) {
            result.error("ACTIVITY_NOT_FOUND", "Activity Not Found ($which): ${anf.message}", null)
        } catch (ex: Exception) {
            result.error("JAVA_EXCEPTION", "Java Exception ($which): ${ex.javaClass.name} - ${ex.message}", null)
        }
    }

    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)

        val out = pendingResult ?: return.also { clearPending() }
        val which = pendingCall ?: "UNKNOWN"

        try {
            if (requestCode == REQUEST_CODE_CONFIG) {
                if (resultCode == Activity.RESULT_OK) {
                    val ok = data?.getBooleanExtra("success", false) ?: false
                    if (ok) {
                        out.success(bundleToMapWithMessage(data, "Configure Success"))
                    } else {
                        out.error("CONFIG_FAIL", "Configure Fail", bundleToMapWithMessage(data, "Configure Fail"))
                    }
                } else {
                    out.error("CONFIG_CANCELED", "Configure Canceled", null)
                }
                return
            }

            if (requestCode == REQUEST_CODE_PAY) {
                if (resultCode == Activity.RESULT_OK) {
                    val ok = data?.getBooleanExtra("isSuccessful", false) ?: false
                    if (ok) {
                        out.success(bundleToMapWithMessage(data, "Pay Success"))
                    } else {
                        val details = bundleToMapWithMessage(data, "Pay Fail")
                        out.error("PAY_FAIL", details["message"]?.toString() ?: "Pay Fail", details)
                    }
                } else {
                    out.error("PAY_CANCELED", "Pay Canceled", null)
                }
                return
            }

            out.error("UNKNOWN_REQUEST", "Unknown requestCode: $requestCode", null)
        } catch (ex: Exception) {
            out.error("JAVA_EXCEPTION", "Java Exception (onActivityResult): ${ex.javaClass.name} - ${ex.message}", null)
        } finally {
            clearPending()
        }
    }

    private fun bundleToMapWithMessage(intent: Intent?, message: String): Map<String, Any?> {
        val map = HashMap<String, Any?>()
        val bundle = intent?.extras
        if (bundle != null) {
            for (key in bundle.keySet()) {
                map[key] = bundle.get(key)
            }
        }
        map["message"] = message
        return map
    }

    private fun clearPending() {
        pendingResult = null
        pendingCall = null
    }
}
