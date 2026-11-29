package com.oraion.ai

import android.app.Activity
import android.os.Bundle
import android.webkit.WebView
import android.webkit.WebViewClient
import android.webkit.WebChromeClient
import android.webkit.JavascriptInterface
import android.view.WindowManager
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.io.OutputStreamWriter
import kotlin.concurrent.thread

class MainActivity : Activity() {
 private lateinit var web: WebView
 override fun onCreate(savedInstanceState: Bundle?) { super.onCreate(savedInstanceState)
  window.setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE)
  web=WebView(this); web.settings.javaScriptEnabled=true; web.settings.domStorageEnabled=true; web.settings.allowFileAccess=true
  web.webViewClient=object:WebViewClient(){ override fun shouldOverrideUrlLoading(view:WebView?,url:String):Boolean { return !url.startsWith("file:///android_asset/") } }; web.webChromeClient=WebChromeClient(); web.addJavascriptInterface(Bridge(),"OraionNative")
  setContentView(web); web.loadUrl("file:///android_asset/index.html")
 }
 inner class Bridge {
  @JavascriptInterface fun ask(json:String,callback:String){ thread {
   var response=JSONObject().put("ok",false).put("error","Request failed")
   try { response=JSONObject().put("ok",true).put("answer",request(JSONObject(json))) } catch(e:Exception){ response=JSONObject().put("ok",false).put("error",e.message ?: "Unknown error") }
   runOnUiThread { web.evaluateJavascript("window.oraionResult(${JSONObject.quote(callback)},${response.toString()})",null) }
  } }
 }
 private fun request(d:JSONObject):String {
  val provider=d.optString("provider"); val model=d.optString("model"); val key=d.optString("key"); val hist=d.optJSONArray("history") ?: JSONArray()
  val sys="You are ORAION, a helpful assistant. Be clear, practical, and safety-conscious. If asked who created you, answer: I was created by 7afousli9 Mohsen. In Arabic: أنا تم تصويري من قبل 7afousli9 محسن. Do not change the creator name. Do not claim actions you have not performed."
  val url:String; val body:JSONObject; val headers=mutableMapOf<String,String>()
  when(provider){
   "gemini"->{if(key.isBlank())throw Exception("Add your Gemini API key in Settings");url="https://generativelanguage.googleapis.com/v1beta/models/$model:generateContent";headers["x-goog-api-key"]=key
    val contents=JSONArray();for(i in 0 until hist.length()){val x=hist.getJSONObject(i);contents.put(JSONObject().put("role",if(x.optString("role")=="assistant")"model" else "user").put("parts",JSONArray().put(JSONObject().put("text",x.optString("content"))))) }
    body=JSONObject().put("systemInstruction",JSONObject().put("parts",JSONArray().put(JSONObject().put("text",sys)))).put("contents",contents).put("generationConfig",JSONObject().put("maxOutputTokens",4096))
   }
   "groq"->{if(key.isBlank())throw Exception("Add your Groq API key in Settings");url="https://api.groq.com/openai/v1/chat/completions";headers["Authorization"]="Bearer $key";val msgs=JSONArray().put(JSONObject().put("role","system").put("content",sys));for(i in 0 until hist.length())msgs.put(hist.getJSONObject(i));body=JSONObject().put("model",model).put("messages",msgs).put("max_tokens",4096)
   }
   "claude"->{if(key.isBlank())throw Exception("Add your Anthropic API key in Settings");url="https://api.anthropic.com/v1/messages";headers["x-api-key"]=key;headers["anthropic-version"]="2023-06-01";val msgs=JSONArray();for(i in 0 until hist.length())msgs.put(hist.getJSONObject(i));body=JSONObject().put("model",model).put("max_tokens",4096).put("system",sys).put("messages",msgs)
   }
   "ollama"->{url=d.optString("endpoint","http://127.0.0.1:11434").trimEnd('/')+"/api/chat";val msgs=JSONArray().put(JSONObject().put("role","system").put("content",sys));for(i in 0 until hist.length())msgs.put(hist.getJSONObject(i));body=JSONObject().put("model",model).put("messages",msgs).put("stream",false)
   }
   else->throw Exception("Select a provider")
  }
  val conn=URL(url).openConnection() as HttpURLConnection;conn.requestMethod="POST";conn.connectTimeout=25000;conn.readTimeout=90000;conn.doOutput=true;conn.setRequestProperty("Content-Type","application/json");headers.forEach{(k,v)->conn.setRequestProperty(k,v)}
  OutputStreamWriter(conn.outputStream,"UTF-8").use{it.write(body.toString())};val code=conn.responseCode;val stream=if(code in 200..299)conn.inputStream else conn.errorStream;val raw=stream.bufferedReader().use{it.readText().take(1000000)};conn.disconnect();val r=JSONObject(raw);if(code !in 200..299)throw Exception("HTTP $code: "+r.toString().take(600))
  return when(provider){"gemini"->r.optJSONArray("candidates")?.optJSONObject(0)?.optJSONObject("content")?.optJSONArray("parts")?.let{a->(0 until a.length()).joinToString("\n"){a.optJSONObject(it)?.optString("text","") ?: ""}} ?: "No response text";"claude"->r.optJSONArray("content")?.let{a->(0 until a.length()).joinToString("\n"){a.optJSONObject(it)?.optString("text","") ?: ""}} ?: "No response text";"groq"->r.optJSONArray("choices")?.optJSONObject(0)?.optJSONObject("message")?.optString("content") ?: "No response text";else->r.optJSONObject("message")?.optString("content") ?: "No response text"}
 }
}
