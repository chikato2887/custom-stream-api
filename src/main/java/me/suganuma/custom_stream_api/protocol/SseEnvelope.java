package me.suganuma.custom_stream_api.protocol;

/**
 * ワイヤ送出単位。{@code type} が SSE の event 名、{@code data} が payload。
 */
public record SseEnvelope(String type, Object data) {

	public static SseEnvelope of(String type, Object data) {
		return new SseEnvelope(type, data);
	}
}
