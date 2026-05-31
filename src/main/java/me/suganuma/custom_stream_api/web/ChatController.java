package me.suganuma.custom_stream_api.web;

import org.springframework.ai.chat.client.ChatClient;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import me.suganuma.custom_stream_api.agent.UiSinkContext;
import me.suganuma.custom_stream_api.mapping.PromptMapper;
import me.suganuma.custom_stream_api.mapping.SseMapper;
import me.suganuma.custom_stream_api.protocol.CompanySseFrame;
import me.suganuma.custom_stream_api.protocol.CompanyUiComponent;
import me.suganuma.custom_stream_api.protocol.SseEnvelope;
import me.suganuma.custom_stream_api.protocol.SseProtocol;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Sinks;

/**
 * 段を繋ぐエントリ。Spring AI 型はここには出てこない。
 * <p>
 * 会話・ステータスのフレーム（advisor 経由）と、ツール結果 UI フレーム（sink 経由）を合流し、
 * ブロック単位に整形して SSE で送出する。sink は Reactor context に載せ、ツール実行側
 * （{@code UiCaptureToolCallingManager}）が取り出す。
 */
@RestController
public class ChatController {

	private final ChatClient chatClient;

	private final PromptMapper promptMapper;

	private final SseMapper sseMapper;

	private final SseProtocol sseProtocol;

	public ChatController(ChatClient chatClient, PromptMapper promptMapper,
			SseMapper sseMapper, SseProtocol sseProtocol) {
		this.chatClient = chatClient;
		this.promptMapper = promptMapper;
		this.sseMapper = sseMapper;
		this.sseProtocol = sseProtocol;
	}

	@PostMapping(value = "/chat", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
	public SseEmitter chat(@RequestBody CompanyRequest request) {
		Sinks.Many<CompanyUiComponent> uiSink = UiSinkContext.newSink();

		// 会話テキスト + ツール call ステータス（LLM ストリーム由来）
		Flux<CompanySseFrame> conversationFrames = this.chatClient.prompt()
				.messages(this.promptMapper.toMessages(request))
				.stream()
				.chatClientResponse()
				.mapNotNull(this.sseMapper::toFrame)
				.doOnComplete(uiSink::tryEmitComplete);

		// ツール結果 UI（sink 由来）。会話ストリームと merge し、ツールが実行された地点に差し込む。
		// UI の emit はツール実行中（会話パイプライン処理中）に同期的に起き、ツール後のテキストは
		// 追従 LLM 呼び出し後に来るため、実運用上は tool_running → ui → ツール後テキスト の順になる。
		Flux<CompanySseFrame> uiFrames = uiSink.asFlux().map(CompanySseFrame.Ui::new);

		Flux<SseEnvelope> envelopes = this.sseProtocol
				.frame(Flux.merge(conversationFrames, uiFrames))
				.contextWrite(ctx -> ctx.put(UiSinkContext.KEY, uiSink));

		return SseBridge.bind(envelopes);
	}
}
