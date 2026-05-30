package me.suganuma.custom_stream_api.protocol;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicReference;

import org.springframework.stereotype.Component;

import reactor.core.publisher.Flux;

/**
 * {@link CompanySseFrame} の連なりを、型ごとのイベント族に整形する。
 * <ul>
 * <li>テキスト: 連続する区間を {@code text-start} / {@code text-delta}(値) / {@code text-end} で括る。</li>
 * <li>ステータス: 連続する区間を {@code status-start} / {@code status-delta}(phase) / {@code status-end} で括る。
 * ツール結果 UI を返す前のツール実行状況の通知に使う。</li>
 * <li>UI: 1 発で確定するので括らず、単一の {@code ui} イベントで component JSON をそのまま送る。</li>
 * </ul>
 * 区間（block）が切り替わる境界でのみ前の block を閉じ、新しい block を開く（遷移ベース）。
 * 入力ストリームは合流済みで逐次（onNext は直列化）のため、開いている block の保持に
 * {@link AtomicReference} を使う。
 */
@Component
public class SseProtocol {

	public Flux<SseEnvelope> frame(Flux<CompanySseFrame> frames) {
		AtomicReference<String> openBlock = new AtomicReference<>(null); // "text" | "status" | null
		return Flux.concat(
				frames.concatMap(frame -> frameOne(frame, openBlock)),
				Flux.defer(() -> closeOpen(openBlock)));
	}

	private Flux<SseEnvelope> frameOne(CompanySseFrame frame, AtomicReference<String> openBlock) {
		List<SseEnvelope> out = new ArrayList<>();

		// UI は括らない単発イベント。開いている block があれば閉じてから送る。
		if (frame instanceof CompanySseFrame.Ui ui) {
			closeInto(out, openBlock);
			out.add(SseEnvelope.of("ui", ui.component()));
			return Flux.fromIterable(out);
		}

		String family;
		SseEnvelope delta;
		if (frame instanceof CompanySseFrame.Status status) {
			family = "status";
			delta = SseEnvelope.of("status-delta", Map.of("phase", status.phase()));
		}
		else {
			CompanySseFrame.Text text = (CompanySseFrame.Text) frame;
			family = "text";
			delta = SseEnvelope.of("text-delta", Map.of("delta", text.delta()));
		}

		if (!family.equals(openBlock.get())) {
			closeInto(out, openBlock);
			out.add(SseEnvelope.of(family + "-start", Map.of()));
			openBlock.set(family);
		}
		out.add(delta);
		return Flux.fromIterable(out);
	}

	private void closeInto(List<SseEnvelope> out, AtomicReference<String> openBlock) {
		String open = openBlock.get();
		if (open != null) {
			out.add(SseEnvelope.of(open + "-end", Map.of()));
			openBlock.set(null);
		}
	}

	private Flux<SseEnvelope> closeOpen(AtomicReference<String> openBlock) {
		List<SseEnvelope> out = new ArrayList<>();
		closeInto(out, openBlock);
		return Flux.fromIterable(out);
	}
}
