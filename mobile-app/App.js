import React, { useState } from "react";
import {
  ActivityIndicator, KeyboardAvoidingView, Platform, SafeAreaView, ScrollView,
  StyleSheet, Text, TextInput, TouchableOpacity, View,
} from "react-native";
import { StatusBar } from "expo-status-bar";
import * as Speech from "expo-speech";
import * as Clipboard from "expo-clipboard";
import { encode } from "base-64";
import { API_URL, API_USER, API_PASSWORD } from "./config";

const utf8ToBinary = (s) => unescape(encodeURIComponent(s));

export default function App() {
  const [text, setText] = useState("");
  const [result, setResult] = useState("");
  const [script, setScript] = useState("arabic");
  const [loading, setLoading] = useState(false);
  const [error, setError] = useState("");

  const translate = async () => {
    if (!text.trim()) return;
    setLoading(true);
    setError("");
    try {
      const res = await fetch(`${API_URL}/translate`, {
        method: "POST",
        headers: {
          "Content-Type": "application/json",
          Authorization: "Basic " + encode(utf8ToBinary(`${API_USER}:${API_PASSWORD}`)),
        },
        body: JSON.stringify({ text, sourceLanguage: "auto", script }),
      });
      const data = await res.json().catch(() => ({}));
      if (res.status === 401) throw new Error("Authentication failed");
      if (!res.ok) throw new Error(data.error || `HTTP ${res.status}`);
      setResult(data.translation);
    } catch (e) {
      setError(e.message === "Network request failed" ? "Cannot reach the server" : e.message);
    } finally {
      setLoading(false);
    }
  };

  const speak = () => result && Speech.speak(result, { language: "ar" });

  return (
    <SafeAreaView style={s.safe}>
      <StatusBar style="dark" />
      <KeyboardAvoidingView behavior={Platform.OS === "ios" ? "padding" : undefined} style={{ flex: 1 }}>
        <ScrollView contentContainerStyle={s.container} keyboardShouldPersistTaps="handled">
          <Text style={s.title}>🇲🇦 Darija Translator</Text>
          <TextInput
            style={s.input} multiline placeholder="Enter text to translate…"
            value={text} onChangeText={setText} textAlignVertical="top"
          />
          <View style={s.row}>
            {["arabic", "latin"].map((k) => (
              <TouchableOpacity key={k} style={[s.chip, script === k && s.chipOn]} onPress={() => setScript(k)}>
                <Text style={script === k ? s.chipTextOn : s.chipText}>{k === "arabic" ? "Arabic script" : "Latin (Arabizi)"}</Text>
              </TouchableOpacity>
            ))}
          </View>
          <TouchableOpacity style={s.primary} onPress={translate} disabled={loading}>
            {loading ? <ActivityIndicator color="#fff" /> : <Text style={s.primaryText}>Translate</Text>}
          </TouchableOpacity>
          {!!error && <Text style={s.error}>{error}</Text>}
          {!!result && (
            <View style={s.resultBox}>
              <Text style={s.result}>{result}</Text>
              <View style={s.row}>
                <TouchableOpacity style={s.btn} onPress={speak}><Text>🔊 Read aloud</Text></TouchableOpacity>
                <TouchableOpacity style={s.btn} onPress={() => Clipboard.setStringAsync(result)}><Text>Copy</Text></TouchableOpacity>
              </View>
            </View>
          )}
        </ScrollView>
      </KeyboardAvoidingView>
    </SafeAreaView>
  );
}

const s = StyleSheet.create({
  safe: { flex: 1, backgroundColor: "#fff" },
  container: { padding: 20 },
  title: { fontSize: 24, fontWeight: "700", marginBottom: 16, marginTop: 10 },
  input: { minHeight: 120, borderWidth: 1, borderColor: "#c4c4cc", borderRadius: 8, padding: 12, fontSize: 16 },
  row: { flexDirection: "row", gap: 8, marginVertical: 10 },
  chip: { paddingVertical: 8, paddingHorizontal: 12, borderWidth: 1, borderColor: "#c4c4cc", borderRadius: 20 },
  chipOn: { backgroundColor: "#c1272d", borderColor: "#c1272d" },
  chipText: { color: "#333" }, chipTextOn: { color: "#fff" },
  primary: { backgroundColor: "#c1272d", padding: 14, borderRadius: 8, alignItems: "center" },
  primaryText: { color: "#fff", fontWeight: "700", fontSize: 16 },
  error: { color: "#c1272d", marginTop: 12 },
  resultBox: { marginTop: 18, padding: 14, borderWidth: 1, borderColor: "#c4c4cc", borderRadius: 8 },
  result: { fontSize: 22, lineHeight: 34 },
  btn: { paddingVertical: 8, paddingHorizontal: 12, borderRadius: 6, backgroundColor: "#f1f1f4" },
});
