import { Platform } from "react-native";

// Android emulator reaches the host machine at 10.0.2.2.
// On a physical phone (Expo Go) put your computer's LAN IP, e.g. "http://192.168.1.20:8080/api".
export const API_URL =
  Platform.OS === "android" ? "http://10.0.2.2:8080/api" : "http://localhost:8080/api";
export const API_USER = "admin";
export const API_PASSWORD = "admin123";
