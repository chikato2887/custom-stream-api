package me.suganuma.custom_stream_api.protocol;

/**
 * ストリーム上を流れる意味的な中身（内部表現）。{@link SseProtocol} がこれを見て
 * ワイヤのイベント名・payload に整形する。ワイヤには直列化しない内部型。
 */
public sealed interface CompanySseFrame {

	/** 会話テキストの増分。 */
	record Text(String delta) implements CompanySseFrame {
	}

	/** ツールが組み立てた独自 UI コンポーネント。 */
	record Ui(CompanyUiComponent component) implements CompanySseFrame {
	}

	/** 進行ステータス（例: "tool_running"）。 */
	record Status(String phase) implements CompanySseFrame {
	}
}
