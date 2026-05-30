package me.suganuma.custom_stream_api.protocol;

import java.util.Map;

/**
 * ツールが組み立てる独自 UI 用 JSON。クライアント表示用に SSE で流しつつ、
 * 同一ペイロードが LLM にも会話履歴として渡る。
 *
 * @param type  UI コンポーネント種別（例: "weather_card"）
 * @param props コンポーネント固有のプロパティ
 */
public record CompanyUiComponent(String type, Map<String, Object> props) {
}
