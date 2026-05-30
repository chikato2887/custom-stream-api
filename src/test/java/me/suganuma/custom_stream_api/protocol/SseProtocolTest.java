package me.suganuma.custom_stream_api.protocol;

import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;

import reactor.core.publisher.Flux;

import static org.assertj.core.api.Assertions.assertThat;

class SseProtocolTest {

	private final SseProtocol protocol = new SseProtocol();

	@Test
	void framesToolStatusThenTextThenUi() {
		// 実ランタイムの順序: ツール実行状況 → 会話テキスト → ツール結果 UI(末尾)
		CompanyUiComponent card = new CompanyUiComponent("weather_card", Map.of("location", "東京"));

		List<SseEnvelope> out = protocol.frame(Flux.just(
				new CompanySseFrame.Status("tool_running"),
				new CompanySseFrame.Text("東"),
				new CompanySseFrame.Text("京の天気"),
				new CompanySseFrame.Ui(card))).collectList().block();

		assertThat(out).extracting(SseEnvelope::type).containsExactly(
				"status-start",
				"status-delta",
				"status-end",
				"text-start",
				"text-delta",
				"text-delta",
				"text-end",
				"ui");

		assertThat(out.get(0).data()).isEqualTo(Map.of());
		assertThat(out.get(1).data()).isEqualTo(Map.of("phase", "tool_running"));
		assertThat(out.get(2).data()).isEqualTo(Map.of());
		assertThat(out.get(3).data()).isEqualTo(Map.of());
		assertThat(out.get(4).data()).isEqualTo(Map.of("delta", "東"));
		assertThat(out.get(5).data()).isEqualTo(Map.of("delta", "京の天気"));
		assertThat(out.get(6).data()).isEqualTo(Map.of());
		assertThat(out.get(7).data()).isSameAs(card);
	}

	@Test
	void textOnlyIsWrappedOnce() {
		List<SseEnvelope> out = protocol.frame(Flux.just(
				new CompanySseFrame.Text("a"),
				new CompanySseFrame.Text("b"))).collectList().block();

		assertThat(out).extracting(SseEnvelope::type).containsExactly(
				"text-start", "text-delta", "text-delta", "text-end");
	}
}
