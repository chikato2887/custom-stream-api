package me.suganuma.custom_stream_api.agent;

import me.suganuma.custom_stream_api.protocol.CompanyUiComponent;
import reactor.core.publisher.Sinks;

/**
 * リクエスト毎の UI sink を Reactor context で受け渡すためのキー定義。
 * <p>
 * Controller が sink を context に載せ、{@link UiCaptureToolCallingManager} が
 * ツール実行中に {@code ToolCallReactiveContextHolder} 経由で取り出す。
 */
public final class UiSinkContext {

	/** Reactor context のキー。値は {@code Sinks.Many<CompanyUiComponent>}。 */
	public static final String KEY = "me.suganuma.custom_stream_api.uiSink";

	private UiSinkContext() {
	}

	/** 型付きの sink を生成する（unicast・バックプレッシャbuffer）。 */
	public static Sinks.Many<CompanyUiComponent> newSink() {
		return Sinks.many().unicast().onBackpressureBuffer();
	}
}
