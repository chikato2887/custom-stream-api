package me.suganuma.custom_stream_api.agent;

import java.util.List;
import java.util.Set;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.ai.chat.messages.Message;
import org.springframework.ai.chat.messages.ToolResponseMessage;
import org.springframework.ai.chat.model.ChatResponse;
import org.springframework.ai.chat.prompt.Prompt;
import org.springframework.ai.model.tool.ToolCallingChatOptions;
import org.springframework.ai.model.tool.ToolCallingManager;
import org.springframework.ai.model.tool.ToolExecutionResult;
import org.springframework.ai.model.tool.internal.ToolCallReactiveContextHolder;
import org.springframework.ai.tool.definition.ToolDefinition;

import tools.jackson.databind.ObjectMapper;

import me.suganuma.custom_stream_api.protocol.CompanyUiComponent;
import reactor.core.publisher.Sinks;
import reactor.util.context.ContextView;

/**
 * {@link ToolCallingManager} の decorator。委譲先（autoconfig の DefaultToolCallingManager）で
 * ツールを実行し、その結果（ツール戻り値 JSON）をリクエスト毎の UI sink にも push する。
 * <p>
 * {@code streamToolCallResponses} はツール <em>call</em> チャンクを流すだけで、{@code returnDirect=false}
 * のツール <em>結果</em> はストリームに出ない（会話履歴経由で LLM にのみ渡る）。クライアントへ結果 UI を
 * 出すために、ここで結果を捕捉して sink に流す。結果は委譲先が会話履歴へ積むので LLM へは従来どおり渡る。
 * <p>
 * sink に流すのは {@link me.suganuma.custom_stream_api.agent.tool.UiTool} が付いたツール
 * （{@code uiToolNames} で渡す）の結果だけ。それ以外のツール（LLM へ渡すだけの生データ等）の結果は
 * クライアントに出さない。
 * <p>
 * sink は ToolCallAdvisor が {@code executeToolCalls} の前後で設定する
 * {@link ToolCallReactiveContextHolder} 経由で Reactor context から取得する。
 */
public class UiCaptureToolCallingManager implements ToolCallingManager {

	private static final Logger log = LoggerFactory.getLogger(UiCaptureToolCallingManager.class);

	private final ToolCallingManager delegate;

	private final ObjectMapper objectMapper;

	private final Set<String> uiToolNames;

	public UiCaptureToolCallingManager(ToolCallingManager delegate, ObjectMapper objectMapper,
			Set<String> uiToolNames) {
		this.delegate = delegate;
		this.objectMapper = objectMapper;
		this.uiToolNames = uiToolNames;
	}

	@Override
	public List<ToolDefinition> resolveToolDefinitions(ToolCallingChatOptions chatOptions) {
		return this.delegate.resolveToolDefinitions(chatOptions);
	}

	@Override
	public ToolExecutionResult executeToolCalls(Prompt prompt, ChatResponse chatResponse) {
		ToolExecutionResult result = this.delegate.executeToolCalls(prompt, chatResponse);
		captureUiResults(result);
		return result;
	}

	private void captureUiResults(ToolExecutionResult result) {
		Sinks.Many<CompanyUiComponent> sink = currentSink();
		if (sink == null) {
			return;
		}
		List<Message> history = result.conversationHistory();
		if (history.isEmpty()) {
			return;
		}
		if (!(history.get(history.size() - 1) instanceof ToolResponseMessage toolResponseMessage)) {
			return;
		}
		for (ToolResponseMessage.ToolResponse response : toolResponseMessage.getResponses()) {
			if (!this.uiToolNames.contains(response.name())) {
				continue;
			}
			CompanyUiComponent component = parseUi(response.responseData());
			if (component != null) {
				sink.tryEmitNext(component);
			}
		}
	}

	private Sinks.Many<CompanyUiComponent> currentSink() {
		ContextView context = ToolCallReactiveContextHolder.getContext();
		return context.getOrDefault(UiSinkContext.KEY, null);
	}

	/**
	 * UI ツールの戻り値 JSON を {@link CompanyUiComponent} に復元する。{@code @UiTool} 付きツールの結果は
	 * {@code CompanyUiComponent} 形のはずなので、復元できない場合はツール側のバグとみなし、warn を出して
	 * sink には流さない（壊れた UI をクライアントに出さない）。
	 */
	private CompanyUiComponent parseUi(String responseData) {
		if (responseData == null || responseData.isBlank()) {
			return null;
		}
		try {
			return this.objectMapper.readValue(responseData, CompanyUiComponent.class);
		}
		catch (Exception ex) {
			log.warn("UI tool result is not a CompanyUiComponent, skipping: {}", ex.getMessage());
			return null;
		}
	}
}
