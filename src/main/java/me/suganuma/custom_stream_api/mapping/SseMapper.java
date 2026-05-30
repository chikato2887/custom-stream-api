package me.suganuma.custom_stream_api.mapping;

import org.springframework.ai.chat.client.ChatClientResponse;
import org.springframework.ai.chat.messages.AssistantMessage;
import org.springframework.ai.chat.model.ChatResponse;
import org.springframework.stereotype.Component;

import me.suganuma.custom_stream_api.protocol.CompanySseFrame;

/**
 * {@link ChatClientResponse} → {@link CompanySseFrame}（out 変換・意味づけ）。
 * <p>
 * ツール <em>結果</em> の UI フレームは sink 経由で別途合流するため、ここでは扱わない。ここで判別するのは
 * ツール <em>call</em> チャンク（→ ステータス）と 会話テキストデルタ。判別できないチャンクは null を返し、
 * 呼び出し側で除外する。
 */
@Component
public class SseMapper {

	public CompanySseFrame toFrame(ChatClientResponse response) {
		ChatResponse chatResponse = response.chatResponse();
		if (chatResponse == null || chatResponse.getResult() == null) {
			return null;
		}
		AssistantMessage output = chatResponse.getResult().getOutput();
		if (output == null) {
			return null;
		}
		if (output.hasToolCalls()) {
			return new CompanySseFrame.Status("tool_running");
		}
		String text = output.getText();
		// 空白のみのデルタは捨てる。UI だけで十分とモデルが判断した場合に text ブロックを出さず ui 単体にする。
		if (text != null && !text.isBlank()) {
			return new CompanySseFrame.Text(text);
		}
		return null;
	}
}
