package me.suganuma.custom_stream_api.web;

import java.io.IOException;

import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import me.suganuma.custom_stream_api.protocol.SseEnvelope;
import reactor.core.Disposable;
import reactor.core.publisher.Flux;

/**
 * {@code Flux<SseEnvelope>} を {@link SseEmitter} に橋渡しする。type を event 名、data を payload に送出。
 * クライアント切断やタイムアウト時には購読を破棄してプロバイダー接続も解放する。
 */
public final class SseBridge {

	private SseBridge() {
	}

	public static SseEmitter bind(Flux<SseEnvelope> flux) {
		SseEmitter emitter = new SseEmitter(0L); // タイムアウト無効。運用に合わせ調整
		Disposable subscription = flux.subscribe(
				envelope -> {
					try {
						emitter.send(SseEmitter.event().name(envelope.type()).data(envelope.data()));
					}
					catch (IOException e) {
						emitter.completeWithError(e);
					}
				},
				emitter::completeWithError,
				emitter::complete);
		emitter.onCompletion(subscription::dispose);
		emitter.onTimeout(subscription::dispose);
		return emitter;
	}
}
