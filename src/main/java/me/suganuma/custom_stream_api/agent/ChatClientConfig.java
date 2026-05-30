package me.suganuma.custom_stream_api.agent;

import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.client.advisor.ToolCallAdvisor;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.ai.model.tool.ToolCallingManager;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.Ordered;

import tools.jackson.databind.ObjectMapper;

import me.suganuma.custom_stream_api.agent.tool.ChoicesTool;
import me.suganuma.custom_stream_api.agent.tool.UiToolNames;
import me.suganuma.custom_stream_api.agent.tool.WeatherCardTool;

/**
 * ChatClient と advisor の配線。
 * <p>
 * ツールループは {@link ToolCallAdvisor} が担う（{@code streamToolCallResponses(true)} でツール call
 * チャンクを下流に通し、status 派生に使う）。ツール実行は {@link UiCaptureToolCallingManager} でラップし、
 * 結果 UI を sink に流す。
 */
@Configuration
public class ChatClientConfig {

	/**
	 * UI ツールの使用を促す既定の system 指示。モデルはツールを使わずテキストで列挙しがちなため、
	 * 選択肢提示・天気表示の場面では対応するツールを使うよう明示する。
	 */
	private static final String SYSTEM_PROMPT = """
			あなたは UI コンポーネントを表示できるツールを持つアシスタントです。次の場面では必ず対応するツールを使い、テキストで代替しないでください。
			- ユーザーに選択肢を提示して選ばせるとき: showChoices ツールを使う（テキストで箇条書きしない）。
			- 天気を伝えるとき: showWeatherCard ツールを使う。
			ツールで UI を表示した後は、状況に応じて本文を出すか判断してください。UI だけで意図が伝わるなら、本文（テキスト）は一切出力しないでください。補足が本当に必要なときだけ短く添えてください。""";

	@Bean
	ChatClient chatClient(ChatModel chatModel, ToolCallingManager toolCallingManager,
			ObjectMapper objectMapper, WeatherCardTool weatherCardTool, ChoicesTool choicesTool) {

		var uiToolNames = UiToolNames.from(WeatherCardTool.class, ChoicesTool.class);
		var uiCaptureManager = new UiCaptureToolCallingManager(toolCallingManager, objectMapper, uiToolNames);

		var toolCallAdvisor = ToolCallAdvisor.builder()
				.toolCallingManager(uiCaptureManager)
				.advisorOrder(Ordered.HIGHEST_PRECEDENCE + 300)
				.streamToolCallResponses(true)
				.build();

		return ChatClient.builder(chatModel)
				.defaultSystem(SYSTEM_PROMPT)
				.defaultTools(weatherCardTool, choicesTool)
				.defaultAdvisors(toolCallAdvisor)
				.build();
	}
}
