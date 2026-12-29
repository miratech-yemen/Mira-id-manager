package com.miratechye.miramanager.core.network

import org.json.JSONObject
import retrofit2.Response

object ApiErrorParser {
    fun <T> parse(response: Response<T>?, fallback: String = "تعذّر إتمام الطلب"): String {
        if (response == null) return "تعذّر الاتصال بالخادم — تحقّق من الإنترنت"
        if (response.isSuccessful) return fallback
        val code = response.code()
        val raw = runCatching { response.errorBody()?.string() }.getOrNull().orEmpty()
        val serverMsg = runCatching {
            val obj = JSONObject(raw)
            obj.optString("message").takeIf { it.isNotBlank() }
                ?: obj.optString("error").takeIf { it.isNotBlank() }
        }.getOrNull()

        if (!serverMsg.isNullOrBlank()) return "$serverMsg ($code)"
        return when (code) {
            401 -> "انتهت صلاحية الجلسة — يُرجى تسجيل الدخول مجدداً"
            403 -> "ليس لديك صلاحية تنفيذ هذا الإجراء ($code)"
            404 -> "المسار أو السجل غير موجود ($code)"
            422 -> "بيانات غير صالحة أو مخالفة للسياسة ($code)"
            429 -> "طلبات كثيرة متتالية — حاول بعد لحظات"
            in 500..599 -> "خطأ داخلي في الخادم ($code)"
            else -> "$fallback ($code)"
        }
    }
}
